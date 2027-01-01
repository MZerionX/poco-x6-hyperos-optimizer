#include <stdint.h>
#include <stddef.h>
#include "zygisk.hpp"

extern "C" {
int open(const char *pathname, int flags, ...);
ssize_t read(int fd, void *buf, size_t count);
ssize_t write(int fd, const void *buf, size_t count);
int close(int fd);
int access(const char *pathname, int mode);
int getpagesize(void);
void *mmap(void *addr, size_t length, int prot, int flags, int fd, off_t offset);
int mprotect(void *addr, size_t len, int prot);
void *memcpy(void *dest, const void *src, size_t n);
void *memset(void *s, int c, size_t n);
size_t strlen(const char *s);
int strcmp(const char *s1, const char *s2);
int strncmp(const char *s1, const char *s2, size_t n);
const void *__system_property_find(const char *name);
int __system_property_get(const char *name, char *value);
int __android_log_print(int prio, const char *tag, const char *fmt, ...);
}

void *__dso_handle = nullptr;

namespace {

constexpr int kO_RDONLY = 0;
constexpr int kF_OK = 0;
constexpr int kPROT_READ = 1;
constexpr int kPROT_WRITE = 2;
constexpr int kMAP_PRIVATE = 0x02;
constexpr int kMAP_FIXED = 0x10;
constexpr int kMAP_ANONYMOUS = 0x20;
constexpr int kANDROID_LOG_INFO = 4;
constexpr int kANDROID_LOG_WARN = 5;
constexpr size_t kPROP_VALUE_MAX = 92;

constexpr const char *kLogTag = "PocoX6-HWUI";
constexpr const char *kDisableFlag = "/data/adb/modules/poco_x6_hyperos3_smooth/disable";
constexpr const char *kConfigPath = "/data/adb/modules/poco_x6_hyperos3_smooth/config.conf";
constexpr const char *kOverridesPath = "/data/adb/poco_x6_smooth_state/hwui_skiagl_pkgs.txt";

struct BionicPropInfo {
    uint32_t serial;
    char value[kPROP_VALUE_MAX];
    char name[0];
};

static_assert(sizeof(BionicPropInfo) == 96, "Bionic prop_info must be 96 bytes");

bool write_all(int fd, const void *buf, size_t len) {
    const uint8_t *p = static_cast<const uint8_t *>(buf);
    size_t done = 0;
    while (done < len) {
        ssize_t n = write(fd, p + done, len - done);
        if (n <= 0) return false;
        done += static_cast<size_t>(n);
    }
    return true;
}

bool read_all(int fd, void *buf, size_t len) {
    uint8_t *p = static_cast<uint8_t *>(buf);
    size_t done = 0;
    while (done < len) {
        ssize_t n = read(fd, p + done, len - done);
        if (n <= 0) return false;
        done += static_cast<size_t>(n);
    }
    return true;
}

void trim_line(char *line, size_t *len_io) {
    size_t len = *len_io;
    while (len > 0 && (line[len - 1] == '\n' || line[len - 1] == '\r' ||
                       line[len - 1] == ' ' || line[len - 1] == '\t' ||
                       line[len - 1] == '"' || line[len - 1] == '\'')) {
        line[--len] = '\0';
    }
    size_t start = 0;
    while (start < len && (line[start] == ' ' || line[start] == '\t' ||
                           line[start] == '"' || line[start] == '\'')) {
        start++;
    }
    if (start > 0) {
        size_t new_len = len - start;
        for (size_t i = 0; i < new_len; i++) line[i] = line[start + i];
        line[new_len] = '\0';
        len = new_len;
    }
    *len_io = len;
}

template <typename Fn>
bool scan_file_lines(const char *path, Fn &&callback) {
    int fd = open(path, kO_RDONLY);
    if (fd < 0) return false;

    char io_buf[1024];
    char line[512];
    size_t line_len = 0;
    bool skip_rest_of_line = false;
    bool matched = false;

    while (!matched) {
        ssize_t n = read(fd, io_buf, sizeof(io_buf));
        if (n <= 0) break;
        for (ssize_t i = 0; i < n; i++) {
            char c = io_buf[i];
            if (c == '\n') {
                if (!skip_rest_of_line) {
                    line[line_len] = '\0';
                    if (callback(line, line_len)) {
                        matched = true;
                        break;
                    }
                }
                line_len = 0;
                skip_rest_of_line = false;
            } else if (!skip_rest_of_line) {
                if (line_len + 1 < sizeof(line)) {
                    line[line_len++] = c;
                } else {
                    skip_rest_of_line = true;
                }
            }
        }
    }
    if (!matched && !skip_rest_of_line && line_len > 0) {
        line[line_len] = '\0';
        matched = callback(line, line_len);
    }
    close(fd);
    return matched;
}

bool is_global_skiavk_enabled() {
    if (access(kDisableFlag, kF_OK) == 0) return false;
    return scan_file_lines(kConfigPath, [](char *line, size_t len) -> bool {
        trim_line(line, &len);
        if (len == 0 || line[0] == '#') return false;
        constexpr const char *kPrefix = "HWUI_RENDERER=";
        constexpr size_t kPrefixLen = 14;
        if (len <= kPrefixLen || strncmp(line, kPrefix, kPrefixLen) != 0) return false;
        char *val = line + kPrefixLen;
        size_t vlen = len - kPrefixLen;
        trim_line(val, &vlen);
        return strcmp(val, "skiavk") == 0;
    });
}

bool is_pkg_in_skiagl_list(const char *base_pkg) {
    if (!base_pkg || !base_pkg[0]) return false;
    return scan_file_lines(kOverridesPath, [base_pkg](char *line, size_t len) -> bool {
        trim_line(line, &len);
        if (len == 0 || line[0] == '#') return false;
        return strcmp(line, base_pkg) == 0;
    });
}

void extract_base_pkg(const char *nice_name, char *out, size_t out_cap) {
    if (!nice_name || out_cap == 0) {
        if (out_cap > 0) out[0] = '\0';
        return;
    }
    size_t i = 0;
    while (i + 1 < out_cap && nice_name[i] != '\0' && nice_name[i] != ':') {
        out[i] = nice_name[i];
        i++;
    }
    out[i] = '\0';
}

bool patch_prop_cow(const char *prop_name, const char *new_val) {
    size_t new_len = strlen(new_val);
    if (new_len == 0 || new_len >= kPROP_VALUE_MAX) return false;

    const void *raw_pi = __system_property_find(prop_name);
    if (!raw_pi) {
        __android_log_print(kANDROID_LOG_WARN, kLogTag, "prop %s not found in __properties__", prop_name);
        return false;
    }

    int psz_i = getpagesize();
    if (psz_i <= 0 || psz_i > 16384) return false;
    size_t page_size = static_cast<size_t>(psz_i);

    uintptr_t pi_addr = reinterpret_cast<uintptr_t>(raw_pi);
    uintptr_t start = pi_addr & ~(page_size - 1);
    uintptr_t end = ((pi_addr + sizeof(BionicPropInfo)) + page_size - 1) & ~(page_size - 1);
    size_t map_len = end - start;
    if (map_len == 0 || map_len > 32768) return false;

    uint8_t backup[32768];
    memcpy(backup, reinterpret_cast<const void *>(start), map_len);

    void *mapped = mmap(reinterpret_cast<void *>(start), map_len,
                        kPROT_READ | kPROT_WRITE,
                        kMAP_PRIVATE | kMAP_ANONYMOUS | kMAP_FIXED, -1, 0);
    if (mapped == reinterpret_cast<void *>(-1) || reinterpret_cast<uintptr_t>(mapped) != start) {
        __android_log_print(kANDROID_LOG_WARN, kLogTag, "mmap CoW failed for %s", prop_name);
        return false;
    }

    memcpy(mapped, backup, map_len);

    BionicPropInfo *pi = reinterpret_cast<BionicPropInfo *>(pi_addr);
    uint32_t old_serial = __atomic_load_n(&pi->serial, __ATOMIC_RELAXED);
    memset(pi->value, 0, sizeof(pi->value));
    memcpy(pi->value, new_val, new_len);
    pi->value[new_len] = '\0';
    // Keep serial even (bit 0 = 0), preserve low sequence counter, clear kLongFlag, encode length in top byte
    uint32_t seq = ((old_serial & 0x0000fffeu) + 2u) & 0x0000fffeu;
    uint32_t new_serial = (static_cast<uint32_t>(new_len) << 24) | seq;
    __atomic_store_n(&pi->serial, new_serial, __ATOMIC_RELEASE);

    mprotect(mapped, map_len, kPROT_READ);

    char verify[kPROP_VALUE_MAX];
    memset(verify, 0, sizeof(verify));
    __system_property_get(prop_name, verify);
    return strcmp(verify, new_val) == 0;
}

void companion_handler(int client_fd) {
    uint8_t decision = 0;
    uint16_t pkg_len = 0;
    char pkg[256];
    memset(pkg, 0, sizeof(pkg));

    if (read_all(client_fd, &pkg_len, sizeof(pkg_len)) &&
        pkg_len > 0 && pkg_len < sizeof(pkg) &&
        read_all(client_fd, pkg, pkg_len)) {
        pkg[pkg_len] = '\0';
        char base_pkg[256];
        extract_base_pkg(pkg, base_pkg, sizeof(base_pkg));
        if (is_global_skiavk_enabled() && is_pkg_in_skiagl_list(base_pkg)) {
            decision = 'G';
        }
    }
    write_all(client_fd, &decision, 1);
}

class HwuiOverrideModule : public zygisk::ModuleBase {
public:
    void onLoad(zygisk::Api *api, JNIEnv *env) override {
        this->api_ = api;
        this->env_ = env;
    }

    void preAppSpecialize(zygisk::AppSpecializeArgs *args) override {
        if (!api_ || !env_ || !args || !args->nice_name) {
            if (api_) api_->setOption(zygisk::DLCLOSE_MODULE_LIBRARY);
            return;
        }
        if (args->is_child_zygote && *args->is_child_zygote) {
            api_->setOption(zygisk::DLCLOSE_MODULE_LIBRARY);
            return;
        }
        if (args->uid == 0) {
            api_->setOption(zygisk::DLCLOSE_MODULE_LIBRARY);
            return;
        }

        const char *nice_c = env_->GetStringUTFChars(args->nice_name, nullptr);
        if (!nice_c) {
            api_->setOption(zygisk::DLCLOSE_MODULE_LIBRARY);
            return;
        }

        char proc_name[256];
        size_t nlen = strlen(nice_c);
        if (nlen >= sizeof(proc_name)) nlen = sizeof(proc_name) - 1;
        memcpy(proc_name, nice_c, nlen);
        proc_name[nlen] = '\0';
        env_->ReleaseStringUTFChars(args->nice_name, nice_c);

        if (nlen == 0 || strcmp(proc_name, "system_server") == 0) {
            api_->setOption(zygisk::DLCLOSE_MODULE_LIBRARY);
            return;
        }

        uint8_t decision = 0;
        int fd = api_->connectCompanion();
        if (fd >= 0) {
            uint16_t send_len = static_cast<uint16_t>(nlen);
            if (write_all(fd, &send_len, sizeof(send_len)) &&
                write_all(fd, proc_name, send_len)) {
                read_all(fd, &decision, 1);
            }
            close(fd);
        }

        if (decision == 'G') {
            if (patch_prop_cow("debug.hwui.renderer", "skiagl")) {
                __android_log_print(kANDROID_LOG_INFO, kLogTag,
                                    "Override debug.hwui.renderer -> skiagl for %s", proc_name);
            }
        }

        api_->setOption(zygisk::DLCLOSE_MODULE_LIBRARY);
    }

private:
    zygisk::Api *api_ = nullptr;
    JNIEnv *env_ = nullptr;
};

} // namespace

REGISTER_ZYGISK_MODULE(HwuiOverrideModule)
REGISTER_ZYGISK_COMPANION(companion_handler)
