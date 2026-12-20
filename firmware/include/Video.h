#pragma once
#include "Bridge.h"

// HY2: opcode, receiver, MHz (LE), command id (LE), CRC. Independent order per lane.
struct Video {
  uint8_t selected=1;
  uint16_t requested[3]={};
  uint64_t last[4]={};
  bool accept(const uint8_t *p,size_t n) {
    if(n!=16 || memcmp(p,"HY2",3) || crc8(p,15)!=p[15]) return false;
    uint8_t op=p[3], id=p[4];
    if(id<1 || id>3 || (op!='S' && op!='F')) return false;
    uint16_t freq=p[5]+256*p[6];
    if(op=='S' ? freq!=0 : (freq<1 || freq>9999)) return false;
    if(op=='F' && id==1 && (freq<1000 || freq>1450)) return false;
    uint64_t seq=0;
    for(int i=0;i<8;i++) seq|=uint64_t(p[7+i])<<(8*i);
    uint8_t lane=op=='S'?0:id;
    if(seq<=last[lane]) return false;
    last[lane]=seq;
    if(op=='S') selected=id;
    else requested[id-1]=freq;
    return true;
  }
};
inline void tramp(uint16_t freq,uint8_t *out) {
  memset(out,0,16);
  out[0]=15; out[1]='F'; out[2]=freq&255; out[3]=freq>>8;
  out[14]=out[1]+out[2]+out[3];
}

// Health check has no receiver or tuning fields. Echo the request nonce.
inline bool makePong(uint8_t* p, size_t n) {
  if(n!=12 || memcmp(p,"HY2?",4)) return false;
  p[3]='!';
  return true;
}
