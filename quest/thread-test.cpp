// Exercise the PS5 worker fallback with a simulated first-create EAGAIN.
#include <cassert>
#include <cerrno>
#include <cstdlib>
#include <cstring>
static bool no_heap;
static int claims, busy;
static int aligned_test(void **ptr, size_t align, size_t size) {
    return no_heap ? ENOMEM : posix_memalign(ptr, align, size);
}
#include <pthread.h>
#include <stop_token>
#include <thread>
#include <atomic>
static int attempts, fallbacks, failures;
static bool exhausted;
static int create_test(pthread_t *t, const pthread_attr_t *attr, void *(*fn)(void *), void *arg) {
    if (++attempts % 2 || exhausted) return EAGAIN;
    return pthread_create(t, attr, fn, arg);
}
extern "C" void pc_vr_note(const char *key, int rc) {
    if (!strcmp(key, "quest.worker.alloc")) { assert(rc == ENOMEM); return; }
    if (!strcmp(key, "quest.worker.reserve")) { if (rc) ++claims; else ++busy; return; }
    if (no_heap && rc == EAGAIN) return;
    if (rc) { assert(exhausted && rc == EAGAIN); ++failures; } else ++fallbacks; }
#define MCVR_QUEST 1
#define posix_memalign aligned_test
#define pthread_create create_test
#include "gv_thread.h"
#undef posix_memalign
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
    exhausted = true;
    try {
        gv::wivrn_remote::small_jthread worker([](std::stop_token) {});
        assert(false);
    } catch (const std::system_error &error) {
        assert(error.code().value() == EAGAIN && failures == 2 && attempts == 66);
    }

    using gv::wivrn_remote::small_jthread;
    no_heap = true;
    // A failed create must release the reserve even without a join.
    try { small_jthread failed([](std::stop_token) {}); assert(false); }
    catch (const std::system_error &e) { assert(e.code().value() == EAGAIN); }
    exhausted = false;
    auto wait = [](std::stop_token s) { while (!s.stop_requested()) std::this_thread::yield(); };
    small_jthread first(wait);
    small_jthread moved(std::move(first));
    try { small_jthread competing(wait); assert(false); }
    catch (const std::system_error &e) { assert(e.code().value() == EAGAIN); }
    assert(claims == 2 && busy == 1);
    moved.request_stop();
    moved.join();
    attempts = 0;
    moved = small_jthread(wait);
    assert(claims == 3);
}
