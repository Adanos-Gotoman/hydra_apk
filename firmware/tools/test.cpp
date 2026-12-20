#include "../include/Video.h"
#include <cassert>
int main(){
  Video v;
  uint8_t probe[12]={72,89,50,63,1,2,3,4,5,6,7,8};
  assert(!makePong(probe,11));
  assert(makePong(probe,12) && probe[3]==33 && probe[11]==8);
  assert(!makePong(probe,12));
  auto send=[&](char op,int id,int f,int seq){
    uint8_t b[16]={'H','Y','2',uint8_t(op),uint8_t(id),uint8_t(f),uint8_t(f>>8),uint8_t(seq)};
    b[15]=crc8(b,15);
    assert(!v.accept(b,15));
    return v.accept(b,16);
  };
  assert(send('F',2,3320,5) && v.selected==1);
  assert(send('S',3,0,8) && send('F',1,1200,2) && send('F',3,5800,6));
  assert(!send('S',1,0,7) && !send('F',2,3450,4));
  assert(!send('S',0,0,10) && !send('S',4,0,11) && !send('S',2,3320,12));
  assert(v.selected==3 && send('S',2,0,13));
  assert(v.requested[0]==1200 && v.requested[1]==3320 && v.requested[2]==5800);
  assert(send('F',1,1258,14));
  assert(!send('F',1,1259,15) && !send('F',1,1234,16) && !send('F',1,5800,17));
  assert(!send('F',2,3300,18) && !send('F',3,5807,19));
  assert(v.requested[0]==1258 && v.last[1]==14 && send('S',1,0,20));
  assert(send('F',2,3330,21) && send('F',3,5880,22));
  uint8_t b[16]; tramp(5800,b);
  assert(b[14]==4 && b[2]==168 && b[3]==22);
}
