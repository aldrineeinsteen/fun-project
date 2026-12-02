package com.aldrineeinsteen.fun.options;

import com.aldrineeinsteen.fun.options.helper.DisplayModeWrapper;
import com.aldrineeinsteen.fun.options.helper.MonitorManager;
import com.aldrineeinsteen.fun.options.helper.MousePositionTracker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.*;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Keep-alive timer utility with multi-monitor support.
 * Moves the mouse periodically to prevent system sleep/lock.
 *
 * <p>Lifecycle: {@code ACTIVE} until the deadline, then {@code WAITING} (no mouse movement, no log noise).
 * While waiting, the first user mouse movement once a later deadline is reachable starts a new
 * {@code ACTIVE} cycle. {@link #stopTimer()} ends everything ({@code STOPPED}).</p>
 */
public class KeepAliveTimer extends UtilityTemplate {
    private static KeepAliveTimer instance;
    private static final Logger logger = LoggerFactory.getLogger(KeepAliveTimer.class);
    private static final int DEFAULT_DELAY_MILLISECONDS = 30 * 1000;
    static final int MAX_DELAY_SECONDS = 3600;
    private static final long WAITING_POLL_MILLISECONDS = 5_000;
    private static final long SLEEP_SLICE_MILLISECONDS = 1_000;
    private static final long NEXT_DAY_THRESHOLD_SECONDS = 12 * 60 * 60;

    enum State { STOPPED, ACTIVE, WAITING }

    private volatile int delayMilliseconds;
    private volatile LocalTime endTime;
    private final Robot robot;
    private final Clock clock;

    private final MonitorManager monitorManager;
    private final MousePositionTracker positionTracker;

    private volatile State state = State.STOPPED;
    private volatile boolean shouldRestart = true;
    /** Deadline of the current (or most recently finished) cycle; null before the first cycle. */
    private volatile LocalDateTime deadline;

    public KeepAliveTimer() throws AWTException {
        this(DEFAULT_DELAY_MILLISECONDS, LocalTime.parse("18:30"));
    }

    public KeepAliveTimer(LocalTime endTime) throws AWTException {
        this(DEFAULT_DELAY_MILLISECONDS, endTime);
    }

    public KeepAliveTimer(int delayMilliseconds, LocalTime endTime) throws AWTException {
        this(delayMilliseconds, endTime, Clock.systemDefaultZone());
    }

    KeepAliveTimer(int delayMilliseconds, LocalTime endTime, Clock clock) throws AWTException {
        this.delayMilliseconds = delayMilliseconds;
        this.endTime = endTime;
        this.clock = clock;
        this.robot = new Robot();
        this.monitorManager = new MonitorManager();
        this.positionTracker = new MousePositionTracker();
    }

    /**
     * The single end-time rule shared by the timer loop and the dashboard.
     * Returns today's {@code endTime}, unless that is more than 12 hours in the past, in which case the end time
     * is taken to mean tomorrow (e.g. started at 23:00 with end time 01:00). A returned deadline that is not after
     * {@code now} means "already finished today".
     */
    static LocalDateTime resolveDeadline(LocalDateTime now, LocalTime endTime) {
        LocalDateTime today = now.toLocalDate().atTime(endTime);
        if (Duration.between(today, now).getSeconds() > NEXT_DAY_THRESHOLD_SECONDS) {
            return today.plusDays(1);
        }
        return today;
    }

    /**
     * Updates end time from CLI input. Supports HH:mm and HHmm formats.
     */
    public synchronized void setEndTimeFromString(String rawEndTime) {
        if (rawEndTime == null || rawEndTime.trim().isEmpty()) {
            logger.warn("Ignoring empty end-time value");
            return;
        }

        String candidate = rawEndTime.trim();
        try {
            LocalTime parsed = parseEndTime(candidate);
            this.endTime = parsed;
            logger.info("Updated keep-alive end time to {} from input '{}'", parsed, rawEndTime);
        } catch (IllegalArgumentException e) {
            logger.warn("Invalid end-time '{}': {}. Keeping existing end time {}", rawEndTime, e.getMessage(), endTime);
        }
    }

    /**
     * Updates delay in seconds from CLI input. Accepts 1..{@value #MAX_DELAY_SECONDS}.
     */
    public synchronized void setDelaySecondsFromString(String rawSeconds) {
        if (rawSeconds == null || rawSeconds.trim().isEmpty()) {
            logger.warn("Ignoring empty seconds value");
            return;
        }

        String candidate = rawSeconds.trim();
        long seconds;
        try {
            seconds = Long.parseLong(candidate);
        } catch (NumberFormatException e) {
            logger.warn("Invalid seconds '{}': must be a whole number. Keeping existing delay {}ms",
                    rawSeconds, delayMilliseconds);
            return;
        }

        if (seconds < 1 || seconds > MAX_DELAY_SECONDS) {
            logger.warn("Invalid seconds '{}': must be between 1 and {}. Keeping existing delay {}ms",
                    rawSeconds, MAX_DELAY_SECONDS, delayMilliseconds);
            return;
        }

        this.delayMilliseconds = (int) seconds * 1000;
        logger.info("Updated keep-alive delay to {} second(s)", seconds);
    }

    private LocalTime parseEndTime(String value) {
        if (value.contains(":")) {
            try {
                return LocalTime.parse(value, DateTimeFormatter.ofPattern("H:mm"));
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("expected HH:mm format");
            }
        }

        // Support HHmm format (e.g. 2359)
        if (value.matches("\\d{4}")) {
            String normalized = value.substring(0, 2) + ":" + value.substring(2);
            try {
                return LocalTime.parse(normalized, DateTimeFormatter.ofPattern("HH:mm"));
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("expected valid HHmm time");
            }
        }

        throw new IllegalArgumentException("expected HH:mm or HHmm format");
    }

    public static synchronized KeepAliveTimer getInstance() {
        if (instance == null) {
            try {
                instance = new KeepAliveTimer();
            } catch (AWTException e) {
                logger.error("Failed to create KeepAliveTimer instance", e);
            }
        }
        return instance;
    }

    @Override
    public void runUtility() {
        if (robot == null || endTime == null || monitorManager.getCurrentDisplayMode() == null) {
            logger.error("KeepAliveTimer is not properly initialized");
            return;
        }

        try {
            while (shouldRestart) {
                runActiveCycle();
                if (!shouldRestart) {
                    break;
                }
                state = State.WAITING;
                logger.info("Reached end time {}; waiting for activity on a later day", deadline);
                if (!waitForActivity()) {
                    break;
                }
            }
        } finally {
            state = State.STOPPED;
        }
    }

    /**
     * Moves the mouse every delay until the deadline of this cycle.
     */
    private void runActiveCycle() {
        deadline = resolveDeadline(now(), endTime);
        state = State.ACTIVE;

        monitorManager.refreshMonitorList();
        DisplayModeWrapper currentDisplay = monitorManager.getCurrentDisplayMode();
        logger.info("Starting keep-alive until {} on monitor: {}x{} (Device: {})",
                deadline,
                currentDisplay.getWidth(),
                currentDisplay.getHeight(),
                currentDisplay.getDevice().getIDstring());

        while (shouldRestart && now().isBefore(deadline)) {
            if (!sleepInterruptibly(delayMilliseconds)) {
                return;
            }
            if (now().isBefore(deadline)) {
                processMouseMovement();
            }
        }
    }

    /**
     * Polls quietly until the user moves the mouse at a time when a later deadline is still ahead.
     *
     * @return true to start a new cycle, false if the timer was stopped or interrupted
     */
    private boolean waitForActivity() {
        LocalDateTime finishedDeadline = deadline;
        Point lastPosition = currentPointerLocation();

        while (shouldRestart) {
            if (!sleepInterruptibly(WAITING_POLL_MILLISECONDS)) {
                return false;
            }
            Point position = currentPointerLocation();
            boolean userMoved = position != null && !position.equals(lastPosition);
            lastPosition = position;

            if (userMoved) {
                LocalDateTime now = now();
                LocalDateTime next = resolveDeadline(now, endTime);
                if (next.isAfter(finishedDeadline) && next.isAfter(now)) {
                    logger.info("Activity detected, resuming keep-alive until {}", next);
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Sleeps in short slices so {@link #stopTimer()} takes effect quickly. Unlike {@code Robot.delay},
     * this has no 60-second limit.
     *
     * @return true if the full duration elapsed, false if stopped or interrupted
     */
    private boolean sleepInterruptibly(long millis) {
        long remaining = millis;
        try {
            while (remaining > 0) {
                if (!shouldRestart) {
                    return false;
                }
                long slice = Math.min(remaining, SLEEP_SLICE_MILLISECONDS);
                Thread.sleep(slice);
                remaining -= slice;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            shouldRestart = false;
            return false;
        }
        return shouldRestart;
    }

    private Point currentPointerLocation() {
        PointerInfo pointerInfo = MouseInfo.getPointerInfo();
        return pointerInfo == null ? null : pointerInfo.getLocation();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    /**
     * Process a single mouse movement cycle
     */
    private void processMouseMovement() {
        Point currentPosition = currentPointerLocation();
        if (currentPosition == null) {
            logger.debug("Pointer location unavailable; skipping this tick");
            return;
        }

        // Update position tracking
        positionTracker.updatePosition(currentPosition);

        // Detect which monitor the mouse is currently on
        DisplayModeWrapper detectedMonitor = monitorManager.detectCurrentMonitor(
            currentPosition.x, currentPosition.y);

        if (detectedMonitor != null && !detectedMonitor.equals(monitorManager.getCurrentDisplayMode())) {
            switchToMonitor(detectedMonitor);
        }

        // If user moved the mouse, don't move it automatically this time
        if (positionTracker.checkAndResetUserMovement()) {
            logger.info("Skipping automatic movement as user moved the mouse");
            return;
        }

        moveMouseAutomatically(currentPosition);
    }

    /**
     * Switch to a different monitor
     */
    private void switchToMonitor(DisplayModeWrapper newMonitor) {
        logger.info("Mouse moved to different monitor: {} - Updating active display",
                newMonitor.getDevice().getIDstring());
        monitorManager.setCurrentDisplayMode(newMonitor);
    }

    /**
     * Perform automatic mouse movement
     */
    private void moveMouseAutomatically(Point currentPosition) {
        DisplayModeWrapper currentDisplay = monitorManager.getCurrentDisplayMode();
        int screenHeight = currentDisplay.getHeight() - 1;
        int screenWidth = currentDisplay.getWidth() - 1;

        // Calculate monitor-relative coordinates
        int monitorRelativeX = currentPosition.x - currentDisplay.getX();
        int monitorRelativeY = currentPosition.y - currentDisplay.getY();

        // Calculate new position
        Point newRelativePosition = positionTracker.calculateNewPosition(
            monitorRelativeX, monitorRelativeY, screenWidth, screenHeight);

        // Convert back to absolute coordinates
        int absoluteX = newRelativePosition.x + currentDisplay.getX();
        int absoluteY = newRelativePosition.y + currentDisplay.getY();

        // Move the mouse
        robot.mouseMove(absoluteX, absoluteY);

        // Store the position we moved to
        positionTracker.recordAutoPosition(new Point(absoluteX, absoluteY));

        logger.info("Updated position - {}, {} on monitor: {} (monitor-relative: {},{}, bounds: {})",
                absoluteX, absoluteY,
                currentDisplay.getDevice().getIDstring(),
                newRelativePosition.x, newRelativePosition.y,
                currentDisplay.getBounds());
    }

    @Override
    protected void logStart() {
        logger.info("Utility: '{}' started successfully", KeepAliveTimer.class.getSimpleName());
    }

    /**
     * Get dashboard data for display
     */
    @Override
    public Map<String, String> getDashboardData() {
        Map<String, String> data = new LinkedHashMap<>();

        DisplayModeWrapper currentDisplay = monitorManager.getCurrentDisplayMode();
        if (currentDisplay != null) {
            data.put("Monitor", String.format("%dx%d",
                currentDisplay.getWidth(), currentDisplay.getHeight()));
            data.put("Device", currentDisplay.getDevice().getIDstring());
        }

        LocalTime configuredEndTime = endTime;
        data.put("End Time", configuredEndTime.format(DateTimeFormatter.ofPattern("HH:mm")));
        data.put("Delay", String.format("%ds", delayMilliseconds / 1000));

        switch (state) {
            case ACTIVE -> data.put("Status", "\u001B[32m✓ Active\u001B[0m");
            case WAITING -> data.put("Status", "\u001B[33m○ Waiting for activity\u001B[0m");
            default -> data.put("Status", "\u001B[31m✗ Stopped\u001B[0m");
        }

        LocalDateTime now = now();
        LocalDateTime cycleDeadline = deadline != null ? deadline : resolveDeadline(now, configuredEndTime);
        long secondsUntilEnd = Duration.between(now, cycleDeadline).getSeconds();
        if (secondsUntilEnd > 0) {
            long hours = secondsUntilEnd / 3600;
            long minutes = (secondsUntilEnd % 3600) / 60;
            data.put("Time Remaining", String.format("%dh %dm", hours, minutes));
        } else {
            data.put("Time Remaining", "Completed - resumes on next activity");
        }

        return data;
    }

    /**
     * Stop the timer and prevent restart. Takes effect within about a second.
     */
    public void stopTimer() {
        shouldRestart = false;
        state = State.STOPPED;
        logger.info("Keep-alive timer stopped");
    }

    /**
     * Check if the timer is actively keeping the system awake
     */
    public boolean isRunning() {
        return state == State.ACTIVE;
    }

    State getState() {
        return state;
    }

    // Getters for testing
    public MonitorManager getMonitorManager() {
        return monitorManager;
    }

    public MousePositionTracker getPositionTracker() {
        return positionTracker;
    }
}

// Made with Bob
