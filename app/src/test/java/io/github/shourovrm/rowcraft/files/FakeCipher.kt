package io.github.shourovrm.rowcraft.files

internal object FakeCipher : TextCipher {
    override fun encrypt(plain: String) = "locked:${plain.reversed()}"

    override fun decrypt(stored: String) =
        stored.takeIf { it.startsWith("locked:") }?.removePrefix("locked:")?.reversed()
}
