# Sourced by setup.sh and film.sh. A screen that does not exist, and programs that draw on the GPU without showing it there.
export DISPLAY=:99
if ! pgrep -f 'Xvfb :99' > /dev/null; then
    setsid Xvfb :99 -screen 0 3840x2160x24 +extension GLX > /tmp/xvfb.log 2>&1 < /dev/null &
    sleep 2
fi

on_gpu() {
    # The film reads the picture by itself, so VirtualGL does not have to copy it to the screen
    VGL_READBACK=none __GL_SYNC_TO_VBLANK=0 vglrun -d egl0 "$@"
}
