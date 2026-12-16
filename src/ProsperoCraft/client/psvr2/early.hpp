// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include <atomic>
namespace prospero_vr {
// One request per process. Never persist the request across a restart.
inline std::atomic<bool> requested{false};
inline bool request_early(unsigned buttons) {
    return (buttons & 6u)==6u && !requested.exchange(true);
}
}
