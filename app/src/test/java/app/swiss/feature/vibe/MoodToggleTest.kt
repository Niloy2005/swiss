package app.swiss.feature.vibe

import app.swiss.core.data.Mood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoodToggleTest {

    @Test
    fun selectsMoodWhenNoneLogged() {
        assertEquals(Mood.LOCKED_IN, MoodToggle.nextMood(null, Mood.LOCKED_IN))
        assertEquals(Mood.CHILL, MoodToggle.nextMood(null, Mood.CHILL))
    }

    @Test
    fun switchesMoodWhenDifferentPillTapped() {
        assertEquals(Mood.TIRED, MoodToggle.nextMood(Mood.LOCKED_IN, Mood.TIRED))
        assertEquals(Mood.STRESSED, MoodToggle.nextMood(Mood.CHILL, Mood.STRESSED))
    }

    @Test
    fun clearsMoodWhenSamePillTappedAgain() {
        assertNull(MoodToggle.nextMood(Mood.LOCKED_IN, Mood.LOCKED_IN))
        assertNull(MoodToggle.nextMood(Mood.STRESSED, Mood.STRESSED))
    }
}
