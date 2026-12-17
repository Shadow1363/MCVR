#include "../../client/launcher/mcvr_heap.hpp"
int main() {
    auto profile = mcvr_heap::begin("mcvr-heap.cfg", "mcvr-heap.boot");
    std::printf("%s %s %s\n",profile.maximum,profile.target,profile.status);
}
