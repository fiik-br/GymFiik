package com.gymfiik.app.data.backup

import android.annotation.SuppressLint
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Cofre da senha usada pelos backups automáticos.
 *
 * A senha é guardada cifrada por uma chave AES-256-GCM não exportável do
 * Android Keystore — nunca em texto puro. Assim o app pode gerar backups sem
 * pedir a senha toda vez, e o arquivo `.gfk` continua abrindo em outro
 * aparelho com essa mesma senha.
 */
class BackupPasswordVault(
    private val context: Context,
    private val preferencesName: String = PREFERENCES_NAME,
    keyAlias: String = KEY_ALIAS,
    private val cipher: BackupPasswordCipher = BackupPasswordCipher(
        AndroidKeystoreBackupKey.secretKey(keyAlias),
    ),
) : AutoBackupPasswordStore {

    private val preferences by lazy {
        context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
    }

    override fun hasPassword(): Boolean =
        preferences.getString(WRAPPED_PASSWORD_KEY, null) != null

    /** Apaga a senha guardada. Não apaga os backups já gravados no Drive. */
    @SuppressLint("UseKtx") // commit() síncrono: o retorno de sucesso é verificado.
    override fun clear() {
        check(preferences.edit().remove(WRAPPED_PASSWORD_KEY).commit()) {
            "Não foi possível remover a senha do backup automático."
        }
    }

    @SuppressLint("UseKtx") // commit() síncrono: o retorno de sucesso é verificado.
    override fun setPassword(password: CharArray) {
        val envelope = cipher.wrap(password)
        val stored = Base64.encodeToString(envelope, Base64.NO_WRAP)
        check(preferences.edit().putString(WRAPPED_PASSWORD_KEY, stored).commit()) {
            "Não foi possível guardar a senha do backup automático."
        }
    }

    /** Lança [InvalidBackupEnvelopeException] se o cofre foi alterado. */
    override fun readPassword(): CharArray? {
        val stored = runCatching { preferences.getString(WRAPPED_PASSWORD_KEY, null) }
            .getOrNull() ?: return null
        val envelope = runCatching {
            Base64.decode(stored, Base64.NO_WRAP)
        }.getOrElse { throw InvalidBackupEnvelopeException() }
        return cipher.unwrap(envelope)
    }

    private companion object {
        const val PREFERENCES_NAME = "gymfiik_backup_vault"
        const val WRAPPED_PASSWORD_KEY = "wrapped_auto_backup_password_v1"
        const val KEY_ALIAS = "gymfiik_auto_backup_wrap_v1"
    }
}

/** Senha necessária para gerar backups automáticos. */
interface AutoBackupPasswordStore {
    fun hasPassword(): Boolean
    fun setPassword(password: CharArray)
    fun readPassword(): CharArray?
    fun clear()
}

/** Chave não exportável do Keystore, criada na primeira vez que é usada. */
private object AndroidKeystoreBackupKey {
    fun secretKey(alias: String): SecretKey {
        val keyStore = runCatching {
            KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        }.getOrElse { throw IllegalStateException("Keystore indisponível", it) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }

        val generator = runCatching {
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        }.getOrElse { throw IllegalStateException("Keystore indisponível", it) }
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }
}
