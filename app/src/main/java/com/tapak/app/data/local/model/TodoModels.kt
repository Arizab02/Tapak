package com.tapak.app.data.local.model

enum class TodoStatus(val defaultCode: String) {
  TO_DO("TO_DO"),
  ON_GOING("ON_GOING"),
  SUCCESS("SUCCESS"),
  FAILED("FAILED"),
  SKIPPED("SKIPPED");

  val isTerminalDone: Boolean
    get() = this == SUCCESS
}

enum class TodoPriority(val level: Int) {
  LOW(0),
  MEDIUM(1),
  HIGH(2),
}

enum class ReminderType {
  OFF,
  NOTIFICATION,
  ALARM,
}
