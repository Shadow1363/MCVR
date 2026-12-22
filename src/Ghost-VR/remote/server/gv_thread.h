// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 theghostonline
//
// Adapted from the tester’s thread-stack patch. Requests a 256 KiB stack and
// falls back to the default stack if that fails. On this console plain
// pthread_create with the default stack can fail with EAGAIN
// ("thread constructor failed: Resource temporarily unavailable") while the
// Java runtime's direct-stack fallback keeps working; the Ghost VR C++ threads
// had no such fallback.
#pragma once

#include <cstddef>
#include <cerrno>
#include <cstdlib>
#ifdef MCVR_QUEST
extern "C" void pc_vr_note(const char *,int);
#endif
#include <memory>
#include <pthread.h>
#include <stop_token>
#include <system_error>
#include <type_traits>
#include <utility>

namespace gv::wivrn_remote
{
class small_jthread
{
public:
	// Enough for the network, sender, worker, acceptor and encoder loops.
	static constexpr std::size_t stack_size = 256 * 1024;

	small_jthread() noexcept = default;
	template <typename F>
		requires(!std::is_same_v<std::decay_t<F>, small_jthread>)
	explicit small_jthread(F && f)
	{
		start(std::forward<F>(f));
	}
	~small_jthread()
	{
		if (joinable())
		{
			request_stop();
			join();
		}
	}
	small_jthread(const small_jthread &) = delete;
	small_jthread & operator=(const small_jthread &) = delete;
	small_jthread(small_jthread && other) noexcept :
	        stop(std::move(other.stop)), thread(other.thread), joinable_(other.joinable_), storage(std::exchange(other.storage, nullptr))
	{
		other.thread = {};
		other.joinable_ = false;
	}
	small_jthread & operator=(small_jthread && other) noexcept
	{
		if (this != &other)
		{
			if (joinable())
			{
				request_stop();
				join();
			}
			stop = std::move(other.stop);
			thread = other.thread;
			joinable_ = other.joinable_;
			storage = std::exchange(other.storage, nullptr);
			other.thread = {};
			other.joinable_ = false;
		}
		return *this;
	}

	bool joinable() const noexcept { return joinable_; }
	void join()
	{
		if (joinable_)
		{
			if (pthread_join(thread, nullptr) != 0) std::terminate();
			std::free(std::exchange(storage, nullptr));
			joinable_ = false;
		}
	}
	void request_stop() { stop.request_stop(); }
	std::stop_token get_stop_token() const noexcept { return stop.get_token(); }

private:
	struct task_base
	{
		std::stop_token token;
		virtual ~task_base() = default;
		virtual void run() = 0;
	};
	template <typename F>
	struct task final : task_base
	{
		F fn;
		explicit task(F fn) : fn(std::move(fn)) {}
		void run() override { fn(token); }
	};

	static void * trampoline(void * p)
	{
		std::unique_ptr<task_base> t(static_cast<task_base *>(p));
		t->run();
		return nullptr;
	}

	template <typename F>
	void start(F && f)
	{
		auto * t = new task<std::decay_t<F>>(std::forward<F>(f));
		t->token = stop.get_token();
		int rc = -1;
		pthread_attr_t attr;
		if (pthread_attr_init(&attr) == 0)
		{
			rc = pthread_attr_setstacksize(&attr, stack_size);
			if (rc == 0)
				rc = pthread_create(&thread, &attr, &small_jthread::trampoline, t);
#ifdef MCVR_QUEST
			// The console can run out of default thread stacks even with Java heap free.
			// A successful fallback belongs to this joinable worker until pthread_join.
			if (rc == EAGAIN && !posix_memalign(&storage, 16384, stack_size)) {
				rc = pthread_attr_setstack(&attr, storage, stack_size);
				if (!rc) rc = pthread_create(&thread, &attr, &small_jthread::trampoline, t);
				pc_vr_note("quest.worker.stack", rc);
				if (rc) std::free(std::exchange(storage, nullptr));
			}
#endif
			pthread_attr_destroy(&attr);
		}
		#ifndef MCVR_QUEST
        if (rc != 0)
            rc = pthread_create(&thread, nullptr, &small_jthread::trampoline, t);
#else
        if (rc != 0) pc_vr_note("quest.worker.error", rc);
#endif
		if (rc != 0)
		{
			delete t;
			throw std::system_error(rc, std::generic_category(), "thread constructor failed");
		}
		joinable_ = true;
	}

	std::stop_source stop;
	pthread_t thread{};
	bool joinable_ = false;
	void *storage = nullptr;
};
} // namespace gv::wivrn_remote
