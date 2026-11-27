package mz.megas

object Ussd {
    val replies = mutableListOf<String>()
    var active = false
    var onResult: ((String) -> Unit)? = null
}Ussd.kt
