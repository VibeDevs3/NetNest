import os
import subprocess
import sys
import shutil

VM_IP = "192.168.0.171"
VM_USER = "root"  # We SSH as root to set things up, but run the service as netnest
REMOTE_DIR = "/opt/netnest/backend"
LOCAL_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "backend"))
TAR_FILE = os.path.abspath(os.path.join(os.path.dirname(__file__), "backend.tar"))

def run_cmd(cmd, shell=False, check=True):
    print(f"Running: {cmd if isinstance(cmd, str) else ' '.join(cmd)}")
    # We use shell=False to avoid powershell parsing issues unless explicitly requested
    result = subprocess.run(cmd, shell=shell, text=True)
    if check and result.returncode != 0:
        print(f"Error executing command: {cmd}")
        sys.exit(1)
    return result.returncode

def deploy():
    print("Starting backend deployment to NetNest VM...")

    # 1. Verify SSH Connectivity
    print("Verifying SSH connectivity...")
    run_cmd(["ssh", "-o", "ConnectTimeout=5", f"{VM_USER}@{VM_IP}", "echo", "SSH Connection Successful"])

    # 1.5 Secure .env configuration on VM
    print("Securing .env on the VM...")
    secure_env_cmds = f"""
    mkdir -p {REMOTE_DIR}
    cd {REMOTE_DIR}
    if [ ! -f .env ]; then
        echo "Creating new .env file on VM..."
        touch .env
    fi
    chown root:root .env
    chmod 600 .env
    if grep -q "development_secret_key_change_me_in_production" .env || ! grep -q "SECRET_KEY=" .env; then
        echo "Generating secure SECRET_KEY on VM..."
        NEW_KEY=$(python3 -c "import secrets; print(secrets.token_hex(32))")
        # Remove old SECRET_KEY if present
        sed -i '/^SECRET_KEY=/d' .env
        echo "SECRET_KEY=\\"$NEW_KEY\\"" >> .env
    fi
    """
    run_cmd(["ssh", f"{VM_USER}@{VM_IP}", secure_env_cmds])

    # 2. Package the backend locally
    print("Packaging backend...")
    if os.path.exists(TAR_FILE):
        os.remove(TAR_FILE)
    
    # Use tar directly. On Windows 10/11 tar is built-in.
    tar_cmd = [
        "tar", "-cvf", TAR_FILE,
        "--exclude=.venv",
        "--exclude=__pycache__",
        "--exclude=.pytest_cache",
        "--exclude=*.sqlite3",
        "--exclude=netnest.db",
        "--exclude=.env",
        "--exclude=tests",
        "-C", LOCAL_DIR, "."
    ]
    run_cmd(tar_cmd)

    # 3. Create non-root user and prepare remote directory
    print("Setting up remote environment and non-root user...")
    prep_cmds = f"""
    id -u netnest &>/dev/null || useradd -r -s /bin/false netnest
    mkdir -p {REMOTE_DIR}
    chown netnest:netnest {REMOTE_DIR}/.env || true
    """
    run_cmd(["ssh", f"{VM_USER}@{VM_IP}", prep_cmds])

    # 4. Transfer the archive
    print("Transferring backend archive...")
    run_cmd(["scp", TAR_FILE, f"{VM_USER}@{VM_IP}:{REMOTE_DIR}/backend.tar"])

    # Clean up local tar file
    os.remove(TAR_FILE)

    # 5. Extract and Setup
    print("Extracting, setting up venv, and installing dependencies...")
    setup_cmds = f"""
    cd {REMOTE_DIR}
    tar -xf backend.tar
    rm backend.tar
    
    # Ensure venv exists and permissions are correct
    python3 -m venv .venv
    .venv/bin/pip install -e .
    
    # Create the database directory or ensure permissions
    chown -R netnest:netnest {REMOTE_DIR}
    """
    run_cmd(["ssh", f"{VM_USER}@{VM_IP}", setup_cmds])

    # 6. Apply Alembic migrations
    print("Applying database migrations...")
    migrate_cmds = f"""
    cd {REMOTE_DIR}
    # Run migrations as netnest user to ensure db ownership is correct
    sudo -u netnest .venv/bin/alembic upgrade head
    """
    run_cmd(["ssh", f"{VM_USER}@{VM_IP}", migrate_cmds])

    # 7. Setup systemd services
    print("Setting up systemd services...")
    systemd_cmds = f"""
    cp {REMOTE_DIR}/netnest-backend.service /etc/systemd/system/
    if [ -f {REMOTE_DIR}/netnest-activity-sync.service ]; then
        cp {REMOTE_DIR}/netnest-activity-sync.service /etc/systemd/system/
        cp {REMOTE_DIR}/netnest-activity-sync.timer /etc/systemd/system/
    fi
    systemctl daemon-reload
    systemctl enable netnest-backend.service
    systemctl restart netnest-backend.service
    if [ -f /etc/systemd/system/netnest-activity-sync.timer ]; then
        systemctl enable --now netnest-activity-sync.timer
    fi
    """
    run_cmd(["ssh", f"{VM_USER}@{VM_IP}", systemd_cmds])

    # 8. Verify service status and health endpoint
    print("Verifying deployment...")
    run_cmd(["ssh", f"{VM_USER}@{VM_IP}", "systemctl status netnest-backend.service --no-pager"])
    
    # Wait and retry health check up to 5 times
    verify_cmd = f"""
    for i in {{1..5}}; do
        if curl -sSf http://localhost:8000/api/v1/health > /dev/null; then
            echo 'Health check passed'
            exit 0
        fi
        echo "Waiting for service to start... ($i/5)"
        sleep 2
    done
    echo 'Health check failed'
    exit 1
    """
    run_cmd(["ssh", f"{VM_USER}@{VM_IP}", verify_cmd])
    
    print("Deployment completed and verified successfully!")

if __name__ == "__main__":
    deploy()
