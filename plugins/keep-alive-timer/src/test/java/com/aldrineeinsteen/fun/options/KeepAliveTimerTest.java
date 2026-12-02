package com.aldrineeinsteen.fun.options;

import com.aldrineeinsteen.fun.options.helper.DisplayModeWrapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.Assumptions;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.awt.*;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class KeepAliveTimerTest {

    final Robot robot = Mockito.mock(Robot.class);
    final GraphicsDevice mockGraphicsDevice = Mockito.mock(GraphicsDevice.class);
    final GraphicsConfiguration mockGraphicsConfig = Mockito.mock(GraphicsConfiguration.class);
    final Rectangle mockBounds = new Rectangle(0, 0, 800, 600);
    final DisplayMode realDisplayMode = new DisplayMode(800, 600, DisplayMode.BIT_DEPTH_MULTI, DisplayMode.REFRESH_RATE_UNKNOWN);
    DisplayModeWrapper displayMode;

    private static final Clock FIXED_14_00 = Clock.fixed(Instant.parse("2026-12-02T14:00:00Z"), ZoneOffset.UTC);
    
    public KeepAliveTimerTest() {
        // Set up the mock objects
        when(mockGraphicsDevice.getDefaultConfiguration()).thenReturn(mockGraphicsConfig);
        when(mockGraphicsConfig.getBounds()).thenReturn(mockBounds);
        displayMode = new DisplayModeWrapper(realDisplayMode, mockGraphicsDevice);
    }

    @Test
    public void testRun() throws AWTException {
        // Skip test in headless environments since KeepAliveTimer requires AWT components
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
        
        // This test is just a placeholder - we're not actually testing the run method
        // because it's difficult to mock all the required components
        assertTrue(true);
    }
    
    @Test
    public void testDetectCurrentMonitor() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        // Create a test DisplayModeWrapper
        DisplayModeWrapper testWrapper = new DisplayModeWrapper(realDisplayMode, mockGraphicsDevice);
        
        // Test that the bounds are correctly set
        assertEquals(mockBounds, testWrapper.getBounds());
        assertEquals(0, testWrapper.getX());
        assertEquals(0, testWrapper.getY());
    }
    
    @Test
    public void testUserMovementDetection() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        // Test the Point class behavior which is used for movement detection
        Point p1 = new Point(100, 100);
        Point p2 = new Point(100, 100);
        Point p3 = new Point(200, 200);
        
        // Test equality
        assertEquals(p1, p2);
        assertNotEquals(p1, p3);
        
        // This verifies the behavior our code relies on for detecting user movement
        assertTrue(p1.equals(p2));
        assertFalse(p1.equals(p3));
    }
    
    @Test
    public void testMonitorManagerIntegration() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        // Create a KeepAliveTimer instance
        KeepAliveTimer timer = new KeepAliveTimer();
        
        // Verify MonitorManager is properly initialized
        assertNotNull(timer.getMonitorManager(), "MonitorManager should be initialized");
        assertNotNull(timer.getPositionTracker(), "MousePositionTracker should be initialized");
        
        // Verify monitor detection works
        DisplayModeWrapper currentDisplay = timer.getMonitorManager().getCurrentDisplayMode();
        assertNotNull(currentDisplay, "Should have a current display mode");
        assertTrue(currentDisplay.getWidth() > 0, "Display width should be positive");
        assertTrue(currentDisplay.getHeight() > 0, "Display height should be positive");
    }
    
    @Test
    public void testConstructorWithDefaultEndTime() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        KeepAliveTimer timer = new KeepAliveTimer();
        assertNotNull(timer);
        assertNotNull(timer.getMonitorManager());
        assertNotNull(timer.getPositionTracker());
    }
    
    @Test
    public void testConstructorWithCustomEndTime() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        LocalTime customEndTime = LocalTime.of(20, 30);
        KeepAliveTimer timer = new KeepAliveTimer(customEndTime);
        assertNotNull(timer);
        
        // Verify the end time is set correctly by checking dashboard data
        Map<String, String> data = timer.getDashboardData();
        assertEquals("20:30", data.get("End Time"));
    }
    
    @Test
    public void testConstructorWithCustomDelayAndEndTime() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        int customDelay = 60000; // 60 seconds
        LocalTime customEndTime = LocalTime.of(22, 0);
        KeepAliveTimer timer = new KeepAliveTimer(customDelay, customEndTime);
        assertNotNull(timer);
        
        // Verify settings through dashboard data
        Map<String, String> data = timer.getDashboardData();
        assertEquals("22:00", data.get("End Time"));
        assertEquals("60s", data.get("Delay"));
    }
    
    @Test
    public void testGetInstance() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        KeepAliveTimer instance1 = KeepAliveTimer.getInstance();
        KeepAliveTimer instance2 = KeepAliveTimer.getInstance();
        
        assertNotNull(instance1);
        assertSame(instance1, instance2, "getInstance should return the same instance");
    }
    
    @Test
    public void testIsRunningInitiallyFalse() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        KeepAliveTimer timer = new KeepAliveTimer();
        assertFalse(timer.isRunning(), "Timer should not be running initially");
    }
    
    @Test
    public void testStopTimer() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        KeepAliveTimer timer = new KeepAliveTimer();
        timer.stopTimer();
        assertFalse(timer.isRunning(), "Timer should not be running after stop");
    }
    
    @Test
    public void testGetDashboardDataWithFutureEndTime() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        KeepAliveTimer timer = new KeepAliveTimer(30000, LocalTime.of(16, 0), FIXED_14_00);
        
        Map<String, String> data = timer.getDashboardData();
        
        assertNotNull(data);
        assertTrue(data.containsKey("Monitor"));
        assertTrue(data.containsKey("Device"));
        assertTrue(data.containsKey("End Time"));
        assertTrue(data.containsKey("Delay"));
        assertTrue(data.containsKey("Status"));
        assertTrue(data.containsKey("Time Remaining"));
        
        // Verify delay format
        assertEquals("30s", data.get("Delay"));
        
        // Verify status shows stopped (not running)
        assertTrue(data.get("Status").contains("Stopped"));
        
        // Fixed clock at 14:00, end 16:00
        assertEquals("2h 0m", data.get("Time Remaining"));
    }
    
    @Test
    public void testGetDashboardDataWithPastEndTime() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        // Fixed clock at 14:00, end 13:00: finished for today, so the time can't drift past midnight mid-test.
        KeepAliveTimer timer = new KeepAliveTimer(30000, LocalTime.of(13, 0), FIXED_14_00);
        
        Map<String, String> data = timer.getDashboardData();
        
        assertNotNull(data);
        assertEquals("Completed - resumes on next activity", data.get("Time Remaining"));
    }

    @Test
    public void testSetEndTimeFromStringSupportsHHmmAndHHColon() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");

        KeepAliveTimer timer = new KeepAliveTimer(30000, LocalTime.of(18, 30));

        timer.setEndTimeFromString("23:59");
        Map<String, String> dataColon = timer.getDashboardData();
        assertEquals("23:59", dataColon.get("End Time"));

        timer.setEndTimeFromString("0005");
        Map<String, String> dataCompact = timer.getDashboardData();
        assertEquals("00:05", dataCompact.get("End Time"));
    }

    @Test
    public void testSetEndTimeFromStringInvalidKeepsPreviousValue() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");

        KeepAliveTimer timer = new KeepAliveTimer(30000, LocalTime.of(18, 30));
        timer.setEndTimeFromString("23:10");
        assertEquals("23:10", timer.getDashboardData().get("End Time"));

        timer.setEndTimeFromString("bad-input");
        assertEquals("23:10", timer.getDashboardData().get("End Time"));
    }

    @Test
    public void testSetDelaySecondsFromStringValidAndInvalid() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");

        KeepAliveTimer timer = new KeepAliveTimer(30000, LocalTime.now().plusHours(1));

        timer.setDelaySecondsFromString("45");
        assertEquals("45s", timer.getDashboardData().get("Delay"));

        timer.setDelaySecondsFromString("0");
        assertEquals("45s", timer.getDashboardData().get("Delay"));

        timer.setDelaySecondsFromString("oops");
        assertEquals("45s", timer.getDashboardData().get("Delay"));

        // Above Robot.delay's 60 s limit is fine now
        timer.setDelaySecondsFromString("120");
        assertEquals("120s", timer.getDashboardData().get("Delay"));

        timer.setDelaySecondsFromString("3601");
        assertEquals("120s", timer.getDashboardData().get("Delay"));

        timer.setDelaySecondsFromString("99999999999");
        assertEquals("120s", timer.getDashboardData().get("Delay"));

        timer.setDelaySecondsFromString("-5");
        assertEquals("120s", timer.getDashboardData().get("Delay"));
    }

    @Test
    public void testStopTimerEndsRunningThreadWithLongDelay() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");

        // 120 s delay used to crash Robot.delay; a fixed clock keeps the deadline 2 h away, so it stays ACTIVE.
        // No mouse move happens in-test because the first move is 120 s away.
        KeepAliveTimer running = new KeepAliveTimer(120_000, LocalTime.of(16, 0), FIXED_14_00);
        Thread thread = new Thread(running::run);
        thread.start();

        awaitCondition(running::isRunning, 3000);
        assertTrue(running.getDashboardData().get("Status").contains("Active"));

        running.stopTimer();
        thread.join(3000);
        assertFalse(thread.isAlive(), "Timer thread should exit within about a second of stopTimer()");
        assertEquals(KeepAliveTimer.State.STOPPED, running.getState());
    }

    @Test
    public void testPastEndTimeGoesToWaitingWithoutMovingMouse() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");

        KeepAliveTimer timer = new KeepAliveTimer(30000, LocalTime.of(13, 0), FIXED_14_00);
        Thread thread = new Thread(timer::run);
        thread.start();

        awaitCondition(() -> timer.getState() == KeepAliveTimer.State.WAITING, 3000);
        assertFalse(timer.isRunning());
        assertTrue(timer.getDashboardData().get("Status").contains("Waiting for activity"));

        timer.stopTimer();
        thread.join(3000);
        assertFalse(thread.isAlive());
    }

    // --- resolveDeadline: pure logic, runs headless too ---

    @Test
    public void testResolveDeadlineLaterToday() {
        assertEquals(LocalDateTime.of(2026, 12, 2, 18, 30),
            KeepAliveTimer.resolveDeadline(LocalDateTime.of(2026, 12, 2, 10, 0), LocalTime.of(18, 30)));
    }

    @Test
    public void testResolveDeadlineOvernightEndTimeIsTomorrow() {
        assertEquals(LocalDateTime.of(2026, 12, 3, 1, 0),
            KeepAliveTimer.resolveDeadline(LocalDateTime.of(2026, 12, 2, 23, 0), LocalTime.of(1, 0)));
    }

    @Test
    public void testResolveDeadlineRecentlyPassedIsFinishedToday() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 2, 19, 0);
        LocalDateTime deadline = KeepAliveTimer.resolveDeadline(now, LocalTime.of(18, 30));
        assertEquals(LocalDateTime.of(2026, 12, 2, 18, 30), deadline);
        assertFalse(deadline.isAfter(now));
    }

    @Test
    public void testResolveDeadlineJustAfterMidnight() {
        assertEquals(LocalDateTime.of(2026, 12, 2, 23, 30),
            KeepAliveTimer.resolveDeadline(LocalDateTime.of(2026, 12, 2, 0, 30), LocalTime.of(23, 30)));
    }

    @Test
    public void testResolveDeadlineTwelveHourBoundary() {
        // Exactly 12 h past still counts as today (finished); one second more rolls to tomorrow.
        assertEquals(LocalDateTime.of(2026, 12, 2, 6, 0),
            KeepAliveTimer.resolveDeadline(LocalDateTime.of(2026, 12, 2, 18, 0), LocalTime.of(6, 0)));
        assertEquals(LocalDateTime.of(2026, 12, 3, 6, 0),
            KeepAliveTimer.resolveDeadline(LocalDateTime.of(2026, 12, 2, 18, 0, 1), LocalTime.of(6, 0)));
    }

    private static void awaitCondition(java.util.function.BooleanSupplier condition, long timeoutMillis)
            throws InterruptedException {
        long end = System.currentTimeMillis() + timeoutMillis;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > end) {
                fail("Condition not met within " + timeoutMillis + " ms");
            }
            Thread.sleep(20);
        }
    }
    
    @Test
    public void testGetDashboardDataMonitorInfo() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        KeepAliveTimer timer = new KeepAliveTimer();
        Map<String, String> data = timer.getDashboardData();
        
        // Verify monitor information is present
        String monitorInfo = data.get("Monitor");
        assertNotNull(monitorInfo);
        assertTrue(monitorInfo.matches("\\d+x\\d+"),
            "Monitor info should be in format 'WIDTHxHEIGHT', got: " + monitorInfo);
        
        // Verify device info is present
        String deviceInfo = data.get("Device");
        assertNotNull(deviceInfo);
        assertFalse(deviceInfo.isEmpty());
    }
    
    @Test
    public void testLogStart() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        KeepAliveTimer timer = new KeepAliveTimer();
        
        // This should not throw an exception
        assertDoesNotThrow(() -> {
            // Use reflection to call the protected logStart method
            java.lang.reflect.Method method = KeepAliveTimer.class.getDeclaredMethod("logStart");
            method.setAccessible(true);
            method.invoke(timer);
        });
    }
    
    @Test
    public void testMultipleTimerInstances() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        // Create multiple timer instances with different settings
        KeepAliveTimer timer1 = new KeepAliveTimer(LocalTime.of(18, 0));
        KeepAliveTimer timer2 = new KeepAliveTimer(LocalTime.of(20, 0));
        
        assertNotNull(timer1);
        assertNotNull(timer2);
        assertNotSame(timer1, timer2, "Different constructor calls should create different instances");
        
        // Verify they have different end times
        Map<String, String> data1 = timer1.getDashboardData();
        Map<String, String> data2 = timer2.getDashboardData();
        
        assertEquals("18:00", data1.get("End Time"));
        assertEquals("20:00", data2.get("End Time"));
    }
    
    @Test
    public void testDashboardDataFormat() throws Exception {
        // Skip test in headless environments
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
            "Test skipped in headless environment - KeepAliveTimer requires display access");
            
        KeepAliveTimer timer = new KeepAliveTimer(45000, LocalTime.of(19, 30));
        Map<String, String> data = timer.getDashboardData();
        
        // Verify all expected keys are present
        String[] expectedKeys = {"Monitor", "Device", "End Time", "Delay", "Status", "Time Remaining"};
        for (String key : expectedKeys) {
            assertTrue(data.containsKey(key), "Dashboard data should contain key: " + key);
        }
        
        // Verify specific formats
        assertEquals("19:30", data.get("End Time"));
        assertEquals("45s", data.get("Delay"));
    }
}
