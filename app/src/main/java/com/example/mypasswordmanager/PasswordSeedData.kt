package com.example.mypasswordmanager

/**
 * Demo seed data inserted once when the database is empty.
 * All values are fictional — not real accounts or credentials.
 */
object PasswordSeedData {

    private val seedTime = System.currentTimeMillis()

    val entries: List<PasswordEntry> = listOf(
        PasswordEntry(
            siteName = "Google",
            username = "alice.demo@gmail.com",
            password = CryptoUtils.encrypt("Demo-G00gle!"),
            websiteUrl = "https://account.google.com",
            lastModifiedAt = seedTime,
        ),
        PasswordEntry(
            siteName = "GitHub",
            username = "dev_student",
            password = CryptoUtils.encrypt("Demo-GitHub1!"),
            websiteUrl = "https://github.com/login",
            lastModifiedAt = seedTime,
        ),
        PasswordEntry(
            siteName = "Netflix",
            username = "watch@example.com",
            password = CryptoUtils.encrypt("Demo-N3tflix!"),
            websiteUrl = "https://www.netflix.com",
            lastModifiedAt = seedTime,
        ),
        PasswordEntry(
            siteName = "University Portal",
            username = "stu2025001",
            password = CryptoUtils.encrypt("Demo-Uni-Portal9"),
            websiteUrl = "https://example.edu.cn/portal/login",
            lastModifiedAt = seedTime,
        ),
        PasswordEntry(
            siteName = "Amazon",
            username = "shopper_demo",
            password = CryptoUtils.encrypt("Demo-Amzn@2026"),
            websiteUrl = "https://www.amazon.com",
            lastModifiedAt = seedTime,
        ),
    )
}
