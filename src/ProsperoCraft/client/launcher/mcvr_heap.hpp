// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include <cstdio>
#include <fcntl.h>
#include <unistd.h>
#include <sys/stat.h>

namespace mcvr_heap {
struct Profile {
    const char *maximum;
    const char *target;
    const char *status;
};
inline constexpr Profile standard{"-Xmx3072m", "-XX:SoftMaxHeapSize=2304m", "-Dmcvr.heap=3"};
inline constexpr Profile fallback{"-Xmx3072m", "-XX:SoftMaxHeapSize=2304m", "-Dmcvr.heap=recovered"};
inline constexpr Profile enhanced{"-Xmx4096m", "-XX:SoftMaxHeapSize=3072m", "-Dmcvr.heap=4"};
inline constexpr Profile extended{"-Xmx5120m", "-XX:SoftMaxHeapSize=4096m", "-Dmcvr.heap=5"};

// Consume the saved setting before starting HotSpot. The launcher restores it
// only after Java, the library and launcher have initialized successfully.
inline Profile begin(const char *saved, const char *pending) noexcept {
    struct stat info{};
    if (::lstat(pending, &info) == 0) return fallback;
    int fd = ::open(saved, O_RDONLY | O_NOFOLLOW | O_NONBLOCK);
    if (fd < 0) return standard;
    char choice[2]{};
    bool valid = ::fstat(fd, &info) == 0 && S_ISREG(info.st_mode) && info.st_size == 1 &&
                 ::read(fd, choice, sizeof(choice)) == 1 && (choice[0] == '4' || choice[0] == '5');
    ::close(fd);
    if (!valid || ::rename(saved, pending) != 0) return fallback;
    return choice[0] == '4' ? enhanced : extended;
}
}
