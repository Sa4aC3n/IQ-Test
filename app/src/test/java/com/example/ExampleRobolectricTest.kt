package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.AppRepository
import com.example.domain.model.AgeGroupTier
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.QuizEvaluation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("اختبر ذكاءك", appName)
  }

  @Test
  fun `test age and tier calculation`() {
    val tierJunior = AgeGroupTier.fromAge(6)
    assertEquals(AgeGroupTier.JUNIOR, tierJunior)

    val tierIntermediate = AgeGroupTier.fromAge(12)
    assertEquals(AgeGroupTier.INTERMEDIATE, tierIntermediate)

    val tierGenius = AgeGroupTier.fromAge(22)
    assertEquals(AgeGroupTier.GENIUS, tierGenius)
  }

  @Test
  fun `test difficulty progression and stepping`() {
    val easy = DifficultyLevel.EASY
    val nextFromEasy = easy.nextLevel()
    assertEquals(DifficultyLevel.MEDIUM, nextFromEasy)

    val hard = DifficultyLevel.HARD
    val prevFromHard = hard.prevLevel()
    assertEquals(DifficultyLevel.MEDIUM, prevFromHard)
  }

  @Test
  fun `test quiz score evaluation rating`() {
    val eval90 = QuizEvaluation.calculate(9, 10)
    assertTrue(eval90.percentage >= 90)
    assertEquals("🏆", eval90.ratingEmoji)
  }
}

