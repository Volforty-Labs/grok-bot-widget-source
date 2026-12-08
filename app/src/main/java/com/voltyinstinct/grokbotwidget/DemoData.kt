package com.voltyinstinct.grokbotwidget

/** Bundled sample data (the demo data source). No network, no credentials. */
object DemoData {
    private const val MIN = 60_000L

    fun questions(seedAt: Long, scenario: String): List<Question> {
        if (scenario == "empty") return emptyList()
        val base = listOf(
            Question("q_101", "Research assistant", "Should we proceed with the plan as written?", listOf("Yes", "No", "Need more detail"), seedAt - 8 * MIN),
            Question("q_102", "Trading Co-pilot (Copi)", "Raise the stop on the EU position to 4.5%?", listOf("Raise it", "Keep it", "Ask me at open"), seedAt - 64 * MIN),
            Question("q_103", "Ops bot", "The 4pm sync clashes with the dentist. What should I do?", listOf("Move sync to 5pm", "Cancel sync"), seedAt - 3 * 60 * MIN),
            Question("q_104", "Volty", "Which cover photo do you want for the newsletter? Describe it in a sentence or two.", emptyList(), seedAt - 5 * 60 * MIN),
            Question("q_105", "Archivist", "I found 14 duplicate files in the shared folder. Delete the older copies?", listOf("Delete", "Keep all", "Show me first"), seedAt - 22 * 60 * MIN),
        )
        if (scenario != "busy") return base
        val extra = (1..8).map {
            Question("q_2%02d".format(it), listOf("Research assistant", "Ops bot", "Volty", "Copi")[it % 4],
                listOf("Approve draft number $it?", "Pick a time for task $it", "Is source $it trustworthy?")[it % 3],
                if (it % 2 == 0) listOf("Yes", "No") else emptyList(), seedAt - (it * 11L + 2) * MIN)
        }
        return base + extra
    }

    fun volty(seedAt: Long) = Brief("volty", "Volty morning brief", "Volty", seedAt - 95 * MIN,
        "Light day, one decision waiting",
        listOf("3 meetings, the 4pm clashes with the dentist", "Newsletter draft is ready for your cover photo pick", "Server cost is 6% under budget this week", "Parcel from the pharmacy arrives before noon"),
        listOf("Tasks due" to "4", "Meetings" to "3", "Spend" to "-6%"),
        "Good morning. Today is light. The only open decision is the newsletter cover photo. The 4pm sync overlaps with your dentist appointment, so Ops bot asked how to handle it. Everything else is on track. I will check in again at 13:00.")

    fun fund(seedAt: Long) = Brief("fund", "Fund morning brief", "Trading Co-pilot (Copi)", seedAt - 80 * MIN,
        "Book +0.8% overnight, trim EU needs your ok",
        listOf("Rates steady, bonds flat", "Suggest trimming EU exposure by 2%", "Cash is 18% of the book", "Earnings on Thursday for two holdings"),
        listOf("Portfolio" to "+0.8%", "Cash" to "18%", "Top mover" to "NVDA"),
        "Overnight the book gained 0.8%. Risk appetite is steady and bonds are flat. I suggest trimming the EU position by 2% ahead of the open and I have asked for your approval. Two holdings report on Thursday. Sample data for the demo.")

    fun reminders() = listOf(
        Reminder("r1", "Stand-up", 8 * 60 + 30, "Team call"),
        Reminder("r2", "Call the dentist", 11 * 60, "Confirm the 4pm slot"),
        Reminder("r3", "Fund review", 14 * 60, "With Copi"),
        Reminder("r4", "Pick up parcel", 17 * 60 + 30),
        Reminder("r5", "Drink water", null, "Every couple of hours"),
        Reminder("r6", "Stretch", null),
    )

    fun usage() = Usage("Pro plan", 62, 9, 612, 1000, 9, listOf(70, 95, 120, 80, 110, 130, 105))

    fun alerts(seedAt: Long, scenario: String): List<Alert> =
        if (scenario == "empty") emptyList() else listOf(
            Alert("a1", "Tokens at 95% of the daily cap", "Resets in 3 hours. Bots will pause at 100%.", seedAt - 12 * MIN),
            Alert("a2", "Urgent: NVDA down 6% pre-market", "Your stop level is 1.8% away.", seedAt - 41 * MIN),
            Alert("a3", "Plan quota running out", "Pro plan at 90% with 9 days left.", seedAt - 2 * 60 * MIN),
        )

    fun bots(seedAt: Long) = listOf(
        Bot("b1", "Research assistant", BotState.WAITING, "Waiting on you: plan question", seedAt - 8 * MIN, "q_101"),
        Bot("b2", "Trading Co-pilot (Copi)", BotState.WAITING, "Waiting on you: EU stop", seedAt - 64 * MIN, "q_102"),
        Bot("b3", "Ops bot", BotState.STUCK, "Calendar sync blocked, needs a decision", seedAt - 3 * 60 * MIN, "q_103"),
        Bot("b4", "Volty", BotState.WORKING, "Writing the newsletter draft", seedAt - 2 * MIN),
        Bot("b5", "Archivist", BotState.WORKING, "Indexing 214 documents", seedAt - 5 * MIN),
        Bot("b6", "Watchdog", BotState.WORKING, "Monitoring quotas", seedAt - 1 * MIN),
    )
}
