#pragma once
#include <stdint.h>
#include <stddef.h>
#include <string.h>

inline uint8_t crc8(const uint8_t* p, size_t n) {
  uint8_t c=0;
  while(n--) {
    c ^= *p++;
    for(int i=0;i<8;i++) c=(c<<1)^((c&128)?0xd5:0);
  }
  return c;
}
inline void packChannels(const uint16_t* channels,uint8_t* out) {
  out[0]=0xee; out[1]=24; out[2]=0x16;
  uint32_t acc=0;
  int bits=0, pos=3;
  for(int i=0;i<16;i++) {
    acc|=uint32_t(channels[i]&2047)<<bits;
    bits+=11;
    while(bits>=8) {
      out[pos++]=acc;
      acc>>=8;
      bits-=8;
    }
  }
  out[25]=crc8(out+2,23);
}
struct Bridge {
  bool active=false;
  uint32_t last=0,seq=0;
  uint16_t channels[16]={};
  uint8_t video=0;
  bool expire(uint32_t now) {
    if(active && now-last>=150) { active=false; return true; }
    return false;
  }
  bool accept(const uint8_t* b,size_t n,uint32_t now) {
    if(n!=42 || memcmp(b,"RC1",3) || b[40]>8 || crc8(b,41)!=b[41]) return false;
    uint32_t s=0;
    for(int i=0;i<4;i++) s|=uint32_t(b[4+i])<<(8*i);
    if(active && (s==seq || s-seq>=0x80000000u)) return false;
    uint16_t tmp[16];
    for(int i=0;i<16;i++) {
      tmp[i]=b[8+i*2]+256*b[9+i*2];
      if(tmp[i]<172 || tmp[i]>1811) return false;
    }
    if(b[3]!=1) return false;
    memcpy(channels,tmp,sizeof(tmp));
    video=b[40]; last=now; seq=s; active=true;
    return true;
  }
};
