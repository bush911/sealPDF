# Preserve BouncyCastle providers & crypto classes required for AES-256 (R=6), Argon2id, AES-GCM & PKCS#7
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**

# Preserve PDFBox encryption, security handlers, COS structures, and font/resource loaders
-keep class com.tom_roush.pdfbox.pdmodel.encryption.** { *; }
-keep class com.tom_roush.pdfbox.cos.** { *; }
-keep class com.tom_roush.pdfbox.android.** { *; }
-keep class com.tom_roush.pdfbox.pdmodel.** { *; }
-dontwarn com.tom_roush.pdfbox.**
-dontwarn com.tom_roush.fontbox.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn org.apache.commons.logging.**
