import org.gradle.tooling.BuildLauncher;
import org.gradle.tooling.GradleConnector;
import org.gradle.tooling.ProjectConnection;
import org.gradle.tooling.internal.consumer.DefaultGradleConnector;

import java.io.File;

/**
 * GradleRunner — menjalankan build Gradle SECARA EMBEDDED (in-process) lewat
 * Gradle Tooling API.
 *
 * Alasan: CLI `gradle`/`./gradlew` selalu men-fork single-use daemon yang
 * berkomunikasi lewat soket TCP loopback, dan semua soket TCP dari proses
 * Java dicegat sandbox VM ini (other_tcp=Deny) — lihat PIPELINE.md §0.
 * Dengan useClasspathDistribution() + embedded(true), build berjalan di
 * dalam JVM proses ini sendiri: tanpa daemon, tanpa soket.
 *
 * Pemakaian:  tools/run-gradle.sh <task>... [--info|--stacktrace]
 * Contoh:     tools/run-gradle.sh assembleDebug
 *             tools/run-gradle.sh clean assembleDebug --info
 *
 * Env:
 *   GRADLE_RUNNER_XMX  heap JVM runner (default 1g; naikkan bila OOM)
 *   GRADLE_USER_HOME   bila diset, dipakai sebagai Gradle user home
 *                      (default: <project>/.gradle-home, hermetic)
 */
public class GradleRunner {
    public static void main(String[] args) throws Exception {
        String projectDir = System.getProperty("project.dir",
                new File("").getAbsolutePath());
        String gradleHome = System.getenv("GRADLE_HOME");
        if (gradleHome == null || gradleHome.isEmpty()) {
            gradleHome = "/home/hatch/workspace/android-tooling/gradle";
        }
        File userHome = null;
        String guh = System.getenv("GRADLE_USER_HOME");
        if (guh != null && !guh.isEmpty()) {
            userHome = new File(guh);
        } else {
            userHome = new File(projectDir, ".gradle-home");
        }

        DefaultGradleConnector connector =
                (DefaultGradleConnector) GradleConnector.newConnector();
        connector.forProjectDirectory(new File(projectDir));
        // Gradle 9.x MENGHAPUS useClasspathDistribution() (dipakai sejak
        // Gradle 8.11.1). Penggantinya: useInstallation() ke direktori
        // Gradle yang sama — dengan embedded(true) build tetap in-process
        // (tanpa daemon, tanpa soket). GRADLE_HOME sudah diekspor
        // run-gradle.sh dari env.
        connector.useInstallation(new File(gradleHome));
        connector.embedded(true);               // tanpa daemon, tanpa soket
        connector.useGradleUserHomeDir(userHome);
        System.out.println("[runner] project=" + projectDir);
        System.out.println("[runner] gradleUserHome=" + userHome.getAbsolutePath());
        System.out.println("[runner] tasks=" + String.join(" ", args));

        int code = 0;
        try (ProjectConnection connection = connector.connect()) {
            BuildLauncher build = connection.newBuild();
            build.forTasks(args);
            build.setStandardOutput(System.out);
            build.setStandardError(System.err);
            build.withArguments("--offline");
            build.run();
            System.out.println("[runner] BUILD SELESAI (embedded, tanpa daemon)");
        } catch (Exception e) {
            System.err.println("[runner] BUILD GAGAL: " + e);
            code = 1;
        }
        // System.exit WAJIB: Tooling API embedded meninggalkan thread
        // non-daemon Gradle (file watcher, executor) yang membuat JVM tidak
        // pernah keluar sendiri — JVM yang menggantung akan menahan lock
        // journal Gradle user home dan menggagalkan build berikutnya.
        System.exit(code);
    }
}
