from pathlib import Path
import os, subprocess, venv
root = Path(__file__).resolve().parent
print("HYDRA-S3: press BOOT after startup to display the Wi-Fi password over USB.")
env = root / '.venv'
python = env / ('Scripts/python.exe' if os.name == 'nt' else 'bin/python')
if not python.exists():
    venv.create(env, with_pip=True)
subprocess.check_call([str(python),'-m','pip','install','platformio>=6.1,<7'])
