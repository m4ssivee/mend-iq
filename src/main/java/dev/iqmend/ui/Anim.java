package dev.iqmend.ui;

/** A value that eases towards its target over real time. */
public final class Anim {
    private float value;
    private float target;
    private long last = -1;

    public Anim(float value) {
        this.value = this.target = value;
    }

    public void target(float target) {
        this.target = target;
    }

    public float get(long now) {
        if (last >= 0) {
            float dt = Math.min(0.1f, (now - last) / 1000f);
            value += (target - value) * Math.min(1f, dt * 14f);
            if (Math.abs(target - value) < 0.002f) value = target;
        }
        last = now;
        return value;
    }
}
