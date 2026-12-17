package com.example

import android.app.Application
import com.example.ai.RotatingAiRouter
import com.example.auth.SupabaseAuthRepository
import com.example.data.AnswerDatabase
import com.example.data.AnswerRepository
import com.example.data.FriendRepository
import com.example.data.SessionPreferences
import com.example.feedback.DeviceFeedbackManager
import java.util.concurrent.TimeUnit
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Protocol

class AnswerHomeApplication : Application() {

  val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
      .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
      .connectTimeout(5, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .build()
  }

  val sessionPreferences: SessionPreferences by lazy {
    SessionPreferences(this)
  }

  val feedbackManager: DeviceFeedbackManager by lazy {
    DeviceFeedbackManager(this)
  }

  val aiRouter: RotatingAiRouter by lazy {
    RotatingAiRouter(okHttpClient)
  }

  val database: AnswerDatabase by lazy {
    AnswerDatabase.getInstance(this)
  }

  val answerRepository: AnswerRepository by lazy {
    AnswerRepository(
      context = this,
      aiRouter = aiRouter,
      answerDao = database.answerDao(),
    )
  }

  val friendRepository: FriendRepository by lazy {
    FriendRepository(
      context = this,
      friendDao = database.friendDao(),
      httpClient = okHttpClient,
      authRepository = authRepository,
    )
  }

  val authRepository: SupabaseAuthRepository by lazy {
    SupabaseAuthRepository(
      httpClient = okHttpClient,
      sessionPreferences = sessionPreferences,
    )
  }
}
