import os
import subprocess
import sys

VM_IP = "192.168.0.171"
VM_USER = "root"
REMOTE_DIR = "/opt/netnest/backend"
LOCAL_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "backend"))

def run_cmd(cmd):
    print(f"Running: {cmd}")
    result = subprocess.run(cmd, shell=True, capture_output=True, text=True)
    if result.returncode != 0:
        print(f"Error executing command: {cmd}")
        print(result.stdout)
        print(result.stderr)
        sys.exit(1)
    print(result.stdout)

def deploy():
    print("Starting backend deployment to NetNest VM...")
    
    # Ensure remote directory exists
    run_cmd(f'ssh {VM_USER}@{VM_IP} "mkdir -p {REMOTE_DIR}"')
    
    # Sync files (using scp recursively, excluding .venv, __pycache__, etc)
    print("Transferring files...")
    # Tar the backend directory excluding unwanted files, then pipe to ssh to extract
    tar_cmd = f'tar -cvf - --exclude=".venv" --exclude="__pycache__" --exclude=".pytest_cache" --exclude="*.sqlite3" --exclude="netnest.db" -C "{LOCAL_DIR}" . | ssh {VM_USER}@{VM_IP} "cd {REMOTE_DIR} && tar -xf -"'
    # Note: On Windows, standard tar might work, but it's easier to use scp or rsync.
    # Since we are on Windows, we can just use scp for the directories.
    # Actually, tar works on Windows 10+
    run_cmd(tar_cmd)
    
    print("Setting up virtual environment and dependencies on VM...")
    setup_cmds = f"""
    cd {REMOTE_DIR}
    python3 -m venv .venv
    .venv/bin/pip install -e .
    """
    run_cmd(f'ssh {VM_USER}@{VM_IP} "{setup_cmds}"')
    
    print("Setting up systemd service...")
    systemd_cmds = f"""
    cp {REMOTE_DIR}/netnest-backend.service /etc/systemd/system/
    systemctl daemon-reload
    systemctl enable netnest-backend.service
    systemctl restart netnest-backend.service
    """
    run_cmd(f'ssh {VM_USER}@{VM_IP} "{systemd_cmds}"')
    
    print("Deployment complete. API should be accessible at http://192.168.0.171:8000/api/v1/health")

if __name__ == "__main__":
    deploy()
