#include "../app/src/sdl/cpp/rm510.h"
#include <assert.h>

int main(void) {
    uint8_t data[] = {2,14,0,0, 0,4, 1,4, 255,3, 0,0, 0,8, 255,255, 1,128};
    HydraReport r;
    assert(hydra_decode(data, sizeof data, &r));
    assert(!r.axes[0] && r.axes[1] == 32 && r.axes[2] == -32);
    assert(r.axes[3] == -32768 && r.axes[4] == 32767 && r.axes[5] == 32767);
    assert(r.buttons == 0x8001);
    assert(!hydra_decode(data, 17, &r) && !hydra_decode(data, 19, &r));
    data[1] = 0;
    assert(!hydra_decode(data, 18, &r));
    return 0;
}
