# Regras ProGuard/R8 customizadas do GymFiik.

# Em release, remove todas as chamadas de android.util.Log. A depuracao
# usa apenas os builds debug; nada de caminho interno, stack trace ou
# detalhe de arquivo vaza para o Logcat em producao.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
}
