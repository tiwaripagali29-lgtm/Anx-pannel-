#include <jni.h>
#include <android/log.h>
#include <dirent.h>
#include <fcntl.h>
#include <unistd.h>
#include <cstdio>
#include <cstring>
#include <cstdlib>
#include <sys/ptrace.h>
#include <sys/wait.h>

#define LOG(...) __android_log_print(ANDROID_LOG_INFO, "ffhack", __VA_ARGS__)

static pid_t g_pid = -1;
static int   g_mem = -1;

extern "C" JNIEXPORT jint JNICALL
Java_com_example_ffhack_NativeBridge_attach(JNIEnv* env, jobject, jstring jpkg) {
    const char* pkg = env->GetStringUTFChars(jpkg, nullptr);
    DIR* d = opendir("/proc");
    if (!d) { env->ReleaseStringUTFChars(jpkg, pkg); return -1; }

    pid_t found = -1;
    dirent* e;
    while ((e = readdir(d))) {
        if (e->d_type != DT_DIR) continue;
        if (!atoi(e->d_name)) continue;
        char path[256], cmd[256];
        snprintf(path, sizeof(path), "/proc/%s/cmdline", e->d_name);
        int fd = open(path, O_RDONLY);
        if (fd < 0) continue;
        ssize_t n = read(fd, cmd, sizeof(cmd) - 1);
        close(fd);
        if (n <= 0) continue;
        cmd[n] = 0;
        if (strstr(cmd, pkg)) { found = atoi(e->d_name); break; }
    }
    closedir(d);
    env->ReleaseStringUTFChars(jpkg, pkg);

    if (found < 0) return -2;
    g_pid = found;

    // try /proc/pid/mem first (works with root)
    char mem[64];
    snprintf(mem, sizeof(mem), "/proc/%d/mem", g_pid);
    g_mem = open(mem, O_RDWR);
    if (g_mem >= 0) return 0;

    // fallback: ptrace attach then open
    if (ptrace(PTRACE_ATTACH, g_pid, 0, 0) < 0) return -3;
    waitpid(g_pid, nullptr, 0);
    g_mem = open(mem, O_RDWR);
    if (g_mem < 0) return -4;
    return 0;
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_ffhack_NativeBridge_detach(JNIEnv*, jobject) {
    if (g_mem >= 0) { close(g_mem); g_mem = -1; }
    if (g_pid > 0) { ptrace(PTRACE_DETACH, g_pid, 0, 0); g_pid = -1; }
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_example_ffhack_NativeBridge_getModuleBase(JNIEnv* env, jobject, jstring jname) {
    if (g_pid < 0) return 0;
    const char* name = env->GetStringUTFChars(jname, nullptr);
    char path[64];
    snprintf(path, sizeof(path), "/proc/%d/maps", g_pid);
    FILE* f = fopen(path, "r");
    if (!f) { env->ReleaseStringUTFChars(jname, name); return 0; }
    char line[512];
    unsigned long base = 0;
    while (fgets(line, sizeof(line), f)) {
        if (strstr(line, name)) {
            sscanf(line, "%lx", &base);
            break;
        }
    }
    fclose(f);
    env->ReleaseStringUTFChars(jname, name);
    return static_cast<jlong>(base);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_example_ffhack_NativeBridge_readInt(JNIEnv*, jobject, jlong addr) {
    if (g_mem < 0) return 0;
    int v = 0;
    pread(g_mem, &v, sizeof(v), addr);
    return v;
}

extern "C" JNIEXPORT jfloat JNICALL
Java_com_example_ffhack_NativeBridge_readFloat(JNIEnv*, jobject, jlong addr) {
    if (g_mem < 0) return 0.0f;
    float v = 0;
    pread(g_mem, &v, sizeof(v), addr);
    return v;
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_example_ffhack_NativeBridge_readLong(JNIEnv*, jobject, jlong addr) {
    if (g_mem < 0) return 0;
    long v = 0;
    pread(g_mem, &v, sizeof(v), addr);
    return static_cast<jlong>(v);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_example_ffhack_NativeBridge_writeFloat(JNIEnv*, jobject, jlong addr, jfloat val) {
    if (g_mem < 0) return JNI_FALSE;
    float v = val;
    ssize_t n = pwrite(g_mem, &v, sizeof(v), addr);
    return n == sizeof(v) ? JNI_TRUE : JNI_FALSE;
}

// basic anti-analysis: detect debugger + emulator
extern "C" JNIEXPORT jboolean JNICALL
Java_com_example_ffhack_NativeBridge_isCompromised(JNIEnv*, jobject) {
    // tracer pid
    FILE* f = fopen("/proc/self/status", "r");
    if (f) {
        char line[256];
        while (fgets(line, sizeof(line), f)) {
            if (strncmp(line, "TracerPid:", 10) == 0) {
                int pid = atoi(line + 10);
                fclose(f);
                if (pid != 0) return JNI_TRUE;
                break;
            }
        }
        if (f) fclose(f);
    }
    // emulator fingerprints
    if (access("/dev/qemu_pipe", F_OK) == 0) return JNI_TRUE;
    if (access("/system/lib/libdroid4x.so", F_OK) == 0) return JNI_TRUE;
    return JNI_FALSE;
}
