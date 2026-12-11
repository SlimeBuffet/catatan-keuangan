# proguard-rules.pro — Catatan Keuangan (dipakai build release saja)
# R8 (minify + shrinkResources) aktif di release. Aturan di bawah menjaga
# hal-hal yang diakses lewat refleksi/kompilasi kode (bukan dari referensi
# langsung) supaya tidak ikut terhapus. Aturan bawaan dari tiap pustaka
# (Room, kotlinx-serialization, CameraX, ML Kit, DataStore) sudah ikut dari
# AAR masing-masing; yang di sini hanya tambahan untuk kode aplikasi sendiri.

# --- Umum: anotasi + signature (dipakai serialization + Room) ---
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# --- Model data aplikasi (dipakai Room + kotlinx-serialization) ---
-keep class id.catatan.keuangan.data.** { *; }
-keepclassmembers class id.catatan.keuangan.data.** { *; }

# --- Room: database + DAO (sebagian sudah dijaga aturan bawaan Room) ---
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Database class * { *; }

# --- kotlinx-serialization: serializer hasil generate ---
-keepclassmembers class * {
    *** Companion;
}
-keep class *$$serializer { *; }
-keepclassmembers class *$$serializer { *; }

# --- CameraX: hindari R8 memangkas provider reflektif (jaga-jaga) ---
-keep class androidx.camera.** { *; }

# --- ML Kit: registrar komponen (dimuat lewat ComponentDiscovery) ---
-keep class com.google.mlkit.** { *; }
-keep class com.google.firebase.components.** { *; }

# --- DataStore Preferences: kunci preferensi dipakai lewat nama ---
-keep class androidx.datastore.** { *; }
