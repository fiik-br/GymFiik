package com.gymfiik.app.data.backup

/**
 * Política de senha para a criação de novos backups. A importação não
 * exige o mínimo, para que arquivos criados por versões antigas (com
 * senhas de 4 caracteres) continuem abrindo; só o teto é aplicado.
 */
object BackupPasswordPolicy {
    const val MIN_LENGTH = 8
    const val MAX_LENGTH = 128

    /** Mensagem para a UI, ou null quando a senha pode ser usada. */
    fun validate(password: String): String? = when {
        password.length < MIN_LENGTH ->
            "A senha precisa ter pelo menos $MIN_LENGTH caracteres."
        password.length > MAX_LENGTH ->
            "A senha pode ter no máximo $MAX_LENGTH caracteres."
        else -> null
    }

    /** Teto aplicado também na importação (PBKDF2 não deve processar texto sem fim). */
    fun isTooLong(password: String): Boolean = password.length > MAX_LENGTH
}
