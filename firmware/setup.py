from pathlib import Path
import os, secrets, subprocess, venv
root = Path(__file__).resolve().parent
key = root / 'include/password.h'
if not key.exists():
    key.write_text('#define HYDRA_PASS "' + secrets.token_hex(8) + '"\n')
print("Wi-Fi HYDRA-C3, password in firmware/include/password.h")
env = root / '.venv'
python = env / ('Scripts/python.exe' if os.name == 'nt' else 'bin/python')
if not python.exists():
    venv.create(env, with_pip=True)
subprocess.check_call([str(python),'-m','pip','install','platformio>=6.1,<7'])
