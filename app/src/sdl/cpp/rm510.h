#ifndef HYDRA_RM510_H
#define HYDRA_RM510_H
#include <stdint.h>

// Layout supplied with the RM510 SDL patch. Axis order is deliberately unassigned.
typedef struct {
    int16_t axes[6];
    uint16_t buttons;
} HydraReport;

static inline int hydra_decode(const uint8_t *p, int length, HydraReport *out)
{
    if (!p || !out || length != 18 || p[0] != 2 || p[1] != 14) return 0;
    for (int i = 0; i < 6; ++i) {
        const int offset = 4 + 2 * i;
        int v = (p[offset] + 256 * p[offset + 1] - 1024) * 32;
        out->axes[i] = (int16_t)(v < -32768 ? -32768 : v > 32767 ? 32767 : v);
    }
    out->buttons = (uint16_t)(p[16] + 256 * p[17]);
    return 1;
}
#endif
