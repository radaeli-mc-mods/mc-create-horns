#!/usr/bin/env bash
# Prepares a Colab machine with an NVIDIA GPU to film, and fails when OpenGL would not run on that GPU.
# Runs on the machine, as root, from the root of the unpacked project.
set -euo pipefail
cd "$(dirname "$0")"

VIRTUALGL=3.1.5
VIRTUALGL_SHA256=df3f7788ce41b182a47c0d298e5cd6d2d63579522cb41825970b7726e825485e

nvidia-smi --query-gpu=name,driver_version,memory.total --format=csv || /opt/bin/nvidia-smi
echo "$(nproc) CPUs, $(free -g | awk '/Mem/ {print $2}') GB of memory, $(df -h --output=avail /content | tail -1) free"

export DEBIAN_FRONTEND=noninteractive
apt-get -qq update
apt-get -qq install -y openjdk-21-jdk xvfb ffmpeg mesa-utils libegl1 libgl1 libglx0 libopengl0 libglu1-mesa \
    libxrandr2 libxinerama1 libxcursor1 libxi6 libxxf86vm1 libxtst6 libxv1 > /tmp/apt.log 2>&1 || { tail -20 /tmp/apt.log; exit 1; }

if ! command -v vglrun > /dev/null; then
    curl -fsSL -o /tmp/virtualgl.deb \
        "https://github.com/VirtualGL/virtualgl/releases/download/$VIRTUALGL/virtualgl_${VIRTUALGL}_amd64.deb"
    echo "$VIRTUALGL_SHA256  /tmp/virtualgl.deb" | sha256sum -c -
    dpkg -i /tmp/virtualgl.deb > /dev/null
fi

# Colab keeps the libraries of the driver out of the usual folders
if [ -d /usr/lib64-nvidia ]; then
    echo /usr/lib64-nvidia > /etc/ld.so.conf.d/nvidia-colab.conf
    ldconfig 2> /dev/null
fi
icd=/usr/share/glvnd/egl_vendor.d/10_nvidia.json
if [ ! -f "$icd" ]; then
    mkdir -p "$(dirname "$icd")"
    echo '{"file_format_version": "1.0.0", "ICD": {"library_path": "libEGL_nvidia.so.0"}}' > "$icd"
fi
ldconfig -p | grep -E 'libEGL_nvidia|libnvidia-glcore|libnvidia-eglcore|libnvidia-encode' || echo "Libraries of the driver for OpenGL are missing"

source ./display.sh
renderer=$(on_gpu glxinfo -B | tee /tmp/glxinfo.log | grep 'OpenGL renderer' || true)
grep -E 'OpenGL (vendor|renderer|core profile version)' /tmp/glxinfo.log || cat /tmp/glxinfo.log
case "$renderer" in
    *NVIDIA*|*Tesla*|*RTX*) echo "OpenGL runs on the GPU" ;;
    *) echo "OpenGL does not run on the GPU"; exit 1 ;;
esac
