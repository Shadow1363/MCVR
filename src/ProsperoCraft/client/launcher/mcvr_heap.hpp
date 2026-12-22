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
inline constexpr Profile size5{"-Xmx5120m", "-XX:SoftMaxHeapSize=4096m", "-Dmcvr.heap=5"};
inline constexpr Profile size6{"-Xmx6144m", "-XX:SoftMaxHeapSize=5120m", "-Dmcvr.heap=6"};
inline constexpr Profile size7{"-Xmx7168m", "-XX:SoftMaxHeapSize=6144m", "-Dmcvr.heap=7"};
inline constexpr Profile standard{"-Xmx8192m", "-XX:SoftMaxHeapSize=7168m", "-Dmcvr.heap=8"};
// Requires the rebuilt 5120-granule HotSpot object. Keep the soft target
// lower than the maximum to leave room for native allocations during bursts.
inline constexpr Profile test10{"-Xmx10240m", "-XX:SoftMaxHeapSize=8192m", "-Dmcvr.heap=10"};

// Consume the saved setting before starting HotSpot. The launcher restores it
// only after Java, the library and launcher have initialized successfully.
inline Profile begin(const char *saved, const char *pending) noexcept {
    struct stat info{};
    if (::lstat(pending, &info) == 0) return fallback;
    int fd = ::open(saved, O_RDONLY | O_NOFOLLOW | O_NONBLOCK);
    if (fd < 0) {
        if (errno != ENOENT) return fallback;
        // First boot needs the same interruption guard as a saved 8 GB preset.
        int marker = ::open(pending, O_WRONLY | O_CREAT | O_EXCL | O_NOFOLLOW, 0600);
        if (marker < 0) return fallback;
        bool ok = ::write(marker, "8", 1) == 1;
        if (::close(marker) != 0 || !ok) return fallback;
        return standard;
    }
    char choice[3]{};
    bool valid = ::fstat(fd, &info) == 0 && S_ISREG(info.st_mode) &&
                 (info.st_size == 1 || info.st_size == 2) &&
                 ::read(fd, choice, sizeof(choice)) == info.st_size;
    ::close(fd);
    if (!valid) return fallback;
    int gb;
    if (info.st_size == 1 && choice[0] >= '3' && choice[0] <= '9') gb = choice[0] - '0';
    else if (info.st_size == 2 && choice[0] == '1' && choice[1] >= '0' && choice[1] <= '2')
        gb = 10 + choice[1] - '0';
    else return fallback;
    if (gb == 3) return compact;
    if (::rename(saved, pending) != 0) return fallback;
    switch (gb) {
        case 4: // Legacy default. Java persists 8 after successful startup.
        case 8: return standard;
        case 5: return size5;
        case 6: return size6;
        case 7: return size7;
        case 10: return test10;
        case 9: case 11: case 12: return standard;
        default: return fallback;
    }
}
}
