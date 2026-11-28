package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SpeedControlTest {
    @Test void percentagesNeverFallBelowBaseline() {
        assertEquals(100, SpeedControl.clamp(-1, 32000));
        assertEquals(100, SpeedControl.clamp(0, 32000));
        assertEquals(100, SpeedControl.clamp(99, 32000));
        assertEquals(32000, SpeedControl.clamp(32001, 32000));
        assertEquals(100, SpeedControl.clamp(0, 0));
    }
    @Test void draggingOnlyProducesHundredPointStepsIncludingEndpoints() {
        for (int max : new int[] {100, 180, 450, 32000, 128000}) {
            for (int i = 0; i <= 1000; i++) {
                int n = SpeedControl.fromSlider(i / 1000.0, max);
                assertTrue(n >= 100 && n <= max);
                assertEquals(0, n % 100);
            }
            assertEquals(100, SpeedControl.fromSlider(0, max));
            assertEquals(SpeedControl.sliderMaximum(max), SpeedControl.fromSlider(1, max));
        }
    }
    @Test void sliderAndPositionRoundTripEveryStep() {
        for (int n = 100; n <= 32000; n += 100)
            assertEquals(n, SpeedControl.fromSlider(SpeedControl.position(n, 32000), 32000));
    }
    @Test void customCeilingDoesNotForceTypedValuesToSliderSteps() {
        assertEquals(450, SpeedControl.clamp(450, 450));
        assertEquals(175, SpeedControl.clamp(175, 180));
        assertEquals(400, SpeedControl.sliderMaximum(450));
        assertEquals(100, SpeedControl.sliderMaximum(180));
    }
    @Test void keyboardMovesExactlyOneStepAndSnapsTypedIntermediateValues() {
        assertEquals(300, SpeedControl.move(200, 32000, true));
        assertEquals(100, SpeedControl.move(200, 32000, false));
        assertEquals(200, SpeedControl.move(175, 32000, true));
        assertEquals(100, SpeedControl.move(175, 32000, false));
        assertEquals(100, SpeedControl.move(100, 32000, false));
        assertEquals(32000, SpeedControl.move(32000, 32000, true));
    }
}
