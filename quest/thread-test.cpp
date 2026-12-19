// Exercise the PS5 worker fallback with a simulated first-create EAGAIN.
#include <cassert>
#include <pthread.h>
#include <stop_token>
#include <thread>
#include <atomic>
static int attempts, fallbacks;
static int create_test(pthread_t *t, const pthread_attr_t *attr, void *(*fn)(void *), void *arg) {
    if (++attempts % 2) return EAGAIN;
    return pthread_create(t, attr, fn, arg);
}
extern "C" void pc_vr_note(const char *, int rc) { assert(!rc); ++fallbacks; }
#define MCVR_QUEST 1
#define pthread_create create_test
#include "gv_thread.h"
#undef pthread_create
int main() {
    std::atomic<int> exited{};
    for (int i=0; i<32; i++) {
        gv::wivrn_remote::small_jthread worker;
        worker = gv::wivrn_remote::small_jthread([&](std::stop_token s) {
            while (!s.stop_requested()) std::this_thread::yield();
            ++exited;
        });
        worker.request_stop();
        worker.join();
    }
    assert(exited==32 && fallbacks==32);
}
