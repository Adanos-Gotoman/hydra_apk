#include <Arduino.h>
#include "Video.h"

#ifdef HYDRA_S3_ETH
#include <SPI.h>
#include <Ethernet.h>
#include <EthernetUdp.h>
using SocketUDP = EthernetUDP;
// No SD card or camera attached. Verify wiring for the board revision.
constexpr int A0_PIN=15, A1_PIN=16;
constexpr int lines[]={17,18,21};
bool startNetwork() {
  pinMode(9,OUTPUT);
  digitalWrite(9,LOW); delay(50);
  digitalWrite(9,HIGH); delay(150);
  SPI.begin(13,12,11,14);
  Ethernet.init(14);
  uint8_t mac[]={0x02,0x48,0x59,0x44,0x52,0x41};
  Ethernet.begin(mac,IPAddress(192,168,50,2));
  return Ethernet.hardwareStatus()==EthernetW5500;
}
#else
#include <WiFi.h>
#include <WiFiUdp.h>
#include <Preferences.h>
#include <esp_system.h>
static String apKey;
static void showWifiOnButton() {
  static bool pressed=false;
  const bool down = digitalRead(0)==LOW;
  if(down && !pressed) {
    Serial.printf("HYDRA-S3 / 192.168.4.1 / Wi-Fi: %s\n",apKey.c_str());
  }
  pressed=down;
}
using SocketUDP = WiFiUDP;
constexpr int A0_PIN=4, A1_PIN=5;
constexpr int lines[]={6,7,10};
bool startNetwork() {
  pinMode(0,INPUT_PULLUP);
  if(!WiFi.mode(WIFI_AP)) return false;
  Preferences settings;
  if(!settings.begin("hydra",false)) return false;
  apKey=settings.getString("wifi","");
  if(apKey.length()!=16) {
    char key[17];
    snprintf(key,sizeof(key),"%08lx%08lx",(unsigned long)esp_random(),(unsigned long)esp_random());
    apKey=key;
    if(!settings.putString("wifi",apKey)) return false;
  }
  settings.end();
  return WiFi.softAP("HYDRA-S3",apKey.c_str(),6,false,1);
}
#endif
static SocketUDP rc, selectUdp, tuneUdp, health;
static Video video;
static Bridge bridge;
static QueueHandle_t pending[3];

void route(uint8_t id) {
  // Clear the unused bit first so a 2 <-> 3 transition never selects input 4.
  if(id!=2) digitalWrite(A0_PIN,LOW);
  if(id!=3) digitalWrite(A1_PIN,LOW);
  if(id==2) digitalWrite(A0_PIN,HIGH);
  if(id==3) digitalWrite(A1_PIN,HIGH);
}

void tuneTask(void*) {
  for(;;) {
    for(int i=0;i<3;i++) {
      uint16_t freq;
      if(xQueueReceive(pending[i],&freq,0)!=pdTRUE) continue;
      uint8_t frame[16];
      tramp(freq,frame);
#ifdef HYDRA_TRAMP_TX
      // Only for verified, buffered TX-only inputs. No readback.
      Serial1.begin(9600,SERIAL_8N1,-1,lines[i]);
      Serial1.write(frame,16);
      Serial1.flush();
      Serial1.end();
      pinMode(lines[i],INPUT);
#endif
      Serial.printf("VRX-%d request %u MHz\n",i+1,freq);
    }
    vTaskDelay(1);
  }
}

void service(SocketUDP& udp,char op) {
  int n=udp.parsePacket();
  if(!n) return;
  if(n!=16) {udp.flush();return;}
  uint8_t p[16];
  if(udp.read(p,16)!=16 || p[3]!=op || !video.accept(p,16)) return;
  if(op=='S') route(video.selected);
  else xQueueOverwrite(pending[p[4]-1],&video.requested[p[4]-1]);
  IPAddress host=udp.remoteIP();
  uint16_t port=udp.remotePort();
  if(udp.beginPacket(host,port)) {udp.write(p,16);udp.endPacket();}
}

void setup() {
  pinMode(A0_PIN,OUTPUT); pinMode(A1_PIN,OUTPUT); route(1);
  Serial.begin(115200);
  for(auto &q:pending) {q=xQueueCreate(1,sizeof(uint16_t)); if(!q) ESP.restart();}
  if(xTaskCreate(tuneTask,"tramp",4096,nullptr,1,nullptr)!=pdPASS) ESP.restart();
  if(!startNetwork() ||
     !selectUdp.begin(5006) || !tuneUdp.begin(5007) || !rc.begin(5005) || !health.begin(5008)) {
    delay(2000); ESP.restart();
  }
}
void checkLink() {
  int n=health.parsePacket();
  if(!n) return;
  uint8_t data[12];
  if(n!=12) { health.flush(); return; }
  if(health.read(data,12)!=12 || !makePong(data,12)) return;
  IPAddress host=health.remoteIP();
  uint16_t port=health.remotePort();
  if(health.beginPacket(host,port)) { health.write(data,12); health.endPacket(); }
}

void loop() {
#ifndef HYDRA_S3_ETH
  showWifiOnButton();
#endif
  service(selectUdp,'S');
  service(tuneUdp,'F');
  checkLink();
  bridge.expire(millis());
  int n=rc.parsePacket();
  if(n==42) {
    uint8_t data[42], frame[26];
    if(rc.read(data,42)==42 && bridge.accept(data,42,millis())) {
      packChannels(bridge.channels,frame); // Bench only, no RF output.
    }
  } else if(n) rc.flush();
  delay(1);
}
