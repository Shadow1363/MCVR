// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include <cstdio>
#include <cerrno>
#include <fcntl.h>
#include <unistd.h>
#include <sys/stat.h>

namespace mcvr_heap {
struct Profile {
    const char *maximum;
    const char *target;
    const char *status;
};
inline constexpr Profile compact{"-Xmx3072m", "-XX:SoftMaxHeapSize=2304m", "-Dmcvr.heap=3"};
inline constexpr Profile fallback{"-Xmx3072m", "-XX:SoftMaxHeapSize=2304m", "-Dmcvr.heap=recovered"};
inline constexpr Profile standard{"-Xmx4096m", "-XX:SoftMaxHeapSize=3072m", "-Dmcvr.heap=4"};
inline constexpr Profile extended{"-Xmx5120m", "-XX:SoftMaxHeapSize=4096m", "-Dmcvr.heap=5"};

inline constexpr Profile high{"-Xmx6144m", "-XX:SoftMaxHeapSize=5120m", "-Dmcvr.heap=6"};

inline constexpr Profile test7{"-Xmx7168m", "-XX:SoftMaxHeapSize=6144m", "-Dmcvr.heap=7"};
inline constexpr Profile test8{"-Xmx8192m", "-XX:SoftMaxHeapSize=7168m", "-Dmcvr.heap=8"};

// Consume the saved setting before starting HotSpot. The launcher restores it
// only after Java, the library and launcher have initialized successfully.
inline Profile begin(const char *saved, const char *pending) noexcept {
    struct stat info{};
    if (::lstat(pending, &info) == 0) return fallback;
    int fd = ::open(saved, O_RDONLY | O_NOFOLLOW | O_NONBLOCK);
    if (fd < 0) {
        if (errno != ENOENT) return fallback;
        // First boot needs the same interruption guard as a saved 4 GB preset.
        int marker = ::open(pending, O_WRONLY | O_CREAT | O_EXCL | O_NOFOLLOW, 0600);
        if (marker < 0) return fallback;
        bool ok = ::write(marker, "4", 1) == 1;
        if (::close(marker) != 0 || !ok) return fallback;
        return standard;
    }
    char choice[2]{};
    bool valid = ::fstat(fd, &info) == 0 && S_ISREG(info.st_mode) && info.st_size == 1 &&
                 ::read(fd, choice, sizeof(choice)) == 1 && (choice[0] >= '3' && choice[0] <= '8');
    ::close(fd);
    if (!valid) return fallback;
    if (choice[0] == '3') return compact;
    if (::rename(saved, pending) != 0) return fallback;
    if (choice[0] == '8') return test8;
    if (choice[0] == '7') return test7;
    if (choice[0] == '6') return high;
    return choice[0] == '4' ? standard : extended;
}
}
