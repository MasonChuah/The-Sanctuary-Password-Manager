package com.example.mypasswordmanager

object SiteUrlResolver {

    fun guessUrl(siteName: String): String {
        val s = siteName.trim().lowercase()
        if (s.isEmpty()) return ""

        return when {
            s.contains("google") -> "https://account.google.com"
            s.contains("amazon") -> "https://www.amazon.com"
            s.contains("netflix") -> "https://www.netflix.com"
            s.contains("github") -> "https://github.com/login"
            s.contains("university") || s.contains("portal") || s.contains("campus") -> "https://example.edu.cn"
            else -> {
                val host = s.replace(Regex("[^a-z0-9.-]"), "")
                if (host.isNotEmpty()) "https://$host" else "https://example.com"
            }
        }
    }
}
