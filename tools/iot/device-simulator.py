#!/usr/bin/env python3
"""心飞 WMS IOT 设备模拟器：上报遥测、维护在线状态、接收并回执下行指令。"""

import argparse
import json
import signal
import sys
import time
from datetime import datetime

import paho.mqtt.client as mqtt


def now_ms() -> int:
    return int(time.time() * 1000)


def topic_prefix(args) -> str:
    return f"wms/{args.tenant_id}/{args.device_code}"


class DeviceSimulator:
    def __init__(self, args):
        self.args = args
        self.seq = 0
        self.stopping = False
        self.client = mqtt.Client(
            mqtt.CallbackAPIVersion.VERSION2,
            client_id=f"sim-{args.device_code}-{now_ms()}",
        )
        self.client.on_connect = self.on_connect
        self.client.on_message = self.on_message
        self.client.on_disconnect = self.on_disconnect
        self.client.will_set(
            f"{topic_prefix(args)}/status",
            json.dumps({"status": "offline", "ts": now_ms()}, ensure_ascii=False),
            qos=1,
            retain=True,
        )

    def on_connect(self, client, userdata, flags, reason_code, properties):
        if reason_code != 0:
            print(f"[sim] connect failed: {reason_code}", flush=True)
            return
        command_topic = f"{topic_prefix(self.args)}/cmd"
        client.subscribe(command_topic, qos=1)
        print(f"[sim] connected {self.args.broker}, subscribe {command_topic}", flush=True)
        self.publish_status("online")

    def on_disconnect(self, client, userdata, flags, reason_code, properties):
        if not self.stopping:
            print(f"[sim] disconnected: {reason_code}", flush=True)

    def on_message(self, client, userdata, message):
        try:
            payload = json.loads(message.payload.decode("utf-8"))
            cmd_id = payload.get("cmdId")
            command = payload.get("cmd", "")
            print(f"[sim] command received cmdId={cmd_id} cmd={command} payload={payload.get('payload', '')}", flush=True)
            if cmd_id is None:
                return
            ack = {
                "cmdId": cmd_id,
                "status": "fail" if self.args.ack_fail else "ok",
                "message": "模拟设备执行失败" if self.args.ack_fail else "模拟设备已执行",
                "rawCmd": command,
                "ts": now_ms(),
            }
            ack_topic = f"{topic_prefix(self.args)}/cmd/ack"
            client.publish(ack_topic, json.dumps(ack, ensure_ascii=False), qos=1)
            print(f"[sim] ack published {ack_topic} status={ack['status']}", flush=True)
        except Exception as exc:
            print(f"[sim] command handling failed: {exc}", flush=True)

    def publish_status(self, status: str):
        topic = f"{topic_prefix(self.args)}/status"
        body = json.dumps({"status": status, "ts": now_ms()}, ensure_ascii=False)
        self.client.publish(topic, body, qos=1, retain=True)
        print(f"[sim] status {topic} {body}", flush=True)

    def publish_telemetry(self):
        self.seq += 1
        topic = f"wms/{self.args.tenant_id}/{self.args.device_type}/{self.args.device_code}/telemetry"
        metrics = {"temp": self.args.temp, "hum": self.args.hum, "battery": self.args.battery}
        body = json.dumps({"seq": self.seq, "ts": now_ms(), "metrics": metrics}, ensure_ascii=False)
        self.client.publish(topic, body, qos=1)
        print(f"[sim] telemetry {datetime.now().strftime('%H:%M:%S')} {topic} {body}", flush=True)

    def run(self):
        self.client.connect(self.args.broker, self.args.port, keepalive=30)
        self.client.loop_start()
        try:
            sent = 0
            while not self.stopping and (self.args.count <= 0 or sent < self.args.count):
                self.publish_telemetry()
                sent += 1
                time.sleep(self.args.interval)
            # 指令回执需要等待下行消息，遥测结束后默认再留 2 秒
            if self.args.count > 0:
                time.sleep(2)
        finally:
            self.stopping = True
            self.publish_status("offline")
            time.sleep(0.5)
            self.client.loop_stop()
            self.client.disconnect()


def parse_args():
    parser = argparse.ArgumentParser(description="心飞 WMS MQTT 设备模拟器")
    parser.add_argument("--broker", default="192.168.20.88")
    parser.add_argument("--port", type=int, default=1883)
    parser.add_argument("--tenant-id", default="2125109264488890369")
    parser.add_argument("--device-type", default="ENV_SENSOR")
    parser.add_argument("--device-code", default="ENV-0001")
    parser.add_argument("--temp", type=float, default=9.5)
    parser.add_argument("--hum", type=float, default=55.0)
    parser.add_argument("--battery", type=float, default=90.0)
    parser.add_argument("--interval", type=float, default=5.0)
    parser.add_argument("--count", type=int, default=0, help="上报条数，0 表示持续上报")
    parser.add_argument("--ack-fail", action="store_true", help="模拟设备回执失败")
    return parser.parse_args()


def main():
    args = parse_args()
    simulator = DeviceSimulator(args)

    def stop(_signum, _frame):
        simulator.stopping = True

    signal.signal(signal.SIGINT, stop)
    signal.signal(signal.SIGTERM, stop)
    try:
        simulator.run()
    except KeyboardInterrupt:
        pass
    except Exception as exc:
        print(f"[sim] fatal: {exc}", file=sys.stderr, flush=True)
        sys.exit(1)


if __name__ == "__main__":
    main()
