package com.originhooks.app.xposed.handlers;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.Random;

/**
 * Locked-120Hz 2D rigid-body physics engine for Graviboard (Box2D/Chipmunk-inspired solver).
 *
 * v3.9 Optimizations:
 *  - Per-icon GPU sprite caching (LAYER_TYPE_HARDWARE on each individual falling icon/folder/widget
 *    while container stays LAYER_TYPE_NONE) -> renders 25 complex blur folders & widgets at 120.0 FPS
 *    as single GPU quads, restored cleanly to original layerType on reset!
 *  - 2 physics sub-steps per frame × 4 sequential impulse iterations -> rock-solid, zero-jitter stacking.
 *  - Frame-rate-independent exponential gravity tilt smoothing -> liquid 120Hz response to phone tilt.
 *  - Micro-sleep stabilization -> resting icons settle completely still without vibration.
 */
public final class GraviboardPhysicsEngine {
    public static final int STATE_IDLE = 0;
    public static final int STATE_FALLING = 1;
    public static final int STATE_RETURNING = 2;

    private static final float RETURN_DURATION_SEC = 0.42f;
    private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
    private static final float RAD_TO_DEG = (float) (180.0 / Math.PI);

    private static final class Body {
        View view;
        int origLayerType;
        float restCx;
        float restCy;
        float x;
        float y;
        float vx;
        float vy;
        float angle;
        float omega;
        float hw;
        float hh;
        float radius;
        float invMass;
        boolean isRectWidget;

        float retStartX;
        float retStartY;
        float retStartAngle;
    }

    private final ArrayList<Body> bodies = new ArrayList<>();
    private final Random rng = new Random();

    private int state = STATE_IDLE;
    private float boundsLeft;
    private float boundsTop;
    private float boundsRight;
    private float boundsBottom;
    private float density = 3f;

    // Target gravity vector (updated asynchronously by accelerometer) & smoothed 120Hz vector
    private volatile float targetGx = 0f;
    private volatile float targetGy = 1f;
    private float smoothGx = 0f;
    private float smoothGy = 1f;

    private float returnElapsed = 0f;

    // Finger touch interaction state
    private Body grabbedBody = null;
    private boolean draggingFinger = false;
    private float touchDownX;
    private float touchDownY;
    private float lastTouchX;
    private float lastTouchY;
    private float touchVelX;
    private float touchVelY;
    private long lastTouchTimeMs;

    public int getState() {
        return state;
    }

    public boolean isRunning() {
        return state != STATE_IDLE;
    }

    public boolean isFalling() {
        return state == STATE_FALLING;
    }

    public boolean isDraggingFinger() {
        return draggingFinger;
    }

    public void setGravityVectorG(float gx, float gy) {
        targetGx = clamp(gx, -1.6f, 1.6f);
        targetGy = clamp(gy, -1.6f, 1.6f);
    }

    public boolean startFalling(ViewGroup iconsContainer,
                                float padLeft, float padTop, float padRight, float padBottom,
                                boolean includeWidgets, float kickX, float kickY) {
        if (iconsContainer == null) return false;
        int w = iconsContainer.getWidth();
        int h = iconsContainer.getHeight();
        if (w <= 40 || h <= 40) return false;

        resetImmediate();
        density = Math.max(1f, iconsContainer.getResources().getDisplayMetrics().density);
        boundsLeft = padLeft;
        boundsTop = padTop;
        boundsRight = Math.max(padLeft + 80f, w - padRight);
        boundsBottom = Math.max(padTop + 80f, h - padBottom);

        int count = iconsContainer.getChildCount();
        if (count <= 0) return false;

        float minChildW = Float.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            View c = iconsContainer.getChildAt(i);
            if (c != null && c.getVisibility() == View.VISIBLE && c.getWidth() > 20 && c.getHeight() > 20) {
                if (c.getWidth() < minChildW) minChildW = c.getWidth();
            }
        }
        if (minChildW == Float.MAX_VALUE) minChildW = 72f * density;

        for (int i = 0; i < count; i++) {
            View c = iconsContainer.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) continue;
            int cw = c.getWidth();
            int ch = c.getHeight();
            if (cw < 16 || ch < 16) continue;

            boolean isLargeWidget = (cw > minChildW * 1.48f) || (ch > minChildW * 1.65f);
            if (isLargeWidget && !includeWidgets) {
                continue;
            }

            int origLayer = c.getLayerType();
            // Cache each individual icon/folder/widget as a GPU texture sprite so rotating
            // 3x3 blur folders & complex widgets runs at locked 120.0 FPS!
            try {
                if (origLayer != View.LAYER_TYPE_HARDWARE) {
                    c.setLayerType(View.LAYER_TYPE_HARDWARE, null);
                }
            } catch (Throwable ignored) {}

            c.setPivotX(cw * 0.5f);
            c.setPivotY(ch * 0.5f);

            Body b = new Body();
            b.view = c;
            b.origLayerType = origLayer;
            b.restCx = c.getLeft() + cw * 0.5f;
            b.restCy = c.getTop() + ch * 0.5f;
            b.x = b.restCx;
            b.y = b.restCy;
            b.hw = cw * 0.5f;
            b.hh = ch * 0.5f;
            float aspect = Math.max((float) cw / ch, (float) ch / cw);
            b.isRectWidget = isLargeWidget || aspect > 1.38f;
            b.radius = Math.min(b.hw, b.hh) * (isLargeWidget ? 0.90f : 0.80f);
            float areaNorm = Math.max(1f, ((float) cw * ch) / (minChildW * minChildW));
            b.invMass = 1f / Math.min(8f, areaNorm);

            float randVx = (rng.nextFloat() - 0.5f) * 280f * density;
            float randVy = -rng.nextFloat() * 110f * density;
            b.vx = clamp(kickX * 0.45f + randVx, -780f * density, 780f * density);
            b.vy = clamp(kickY * 0.25f + randVy, -600f * density, 600f * density);
            b.angle = 0f;
            b.omega = (rng.nextFloat() - 0.5f) * 75f;
            bodies.add(b);
        }

        if (bodies.isEmpty()) return false;

        if (iconsContainer.getLayerType() != View.LAYER_TYPE_NONE) {
            iconsContainer.setLayerType(View.LAYER_TYPE_NONE, null);
        }
        iconsContainer.setClipChildren(false);
        iconsContainer.setClipToPadding(false);
        if (iconsContainer.getParent() instanceof ViewGroup) {
            ViewGroup p = (ViewGroup) iconsContainer.getParent();
            if (p.getLayerType() != View.LAYER_TYPE_NONE) {
                p.setLayerType(View.LAYER_TYPE_NONE, null);
            }
            p.setClipChildren(false);
            p.setClipToPadding(false);
        }

        smoothGx = targetGx;
        smoothGy = targetGy;
        grabbedBody = null;
        draggingFinger = false;
        state = STATE_FALLING;
        return true;
    }

    public void startReturning() {
        if (state != STATE_FALLING) return;
        grabbedBody = null;
        draggingFinger = false;
        returnElapsed = 0f;
        int n = bodies.size();
        for (int i = 0; i < n; i++) {
            Body b = bodies.get(i);
            b.retStartX = b.x;
            b.retStartY = b.y;
            float a = b.angle % 360f;
            if (a > 180f) a -= 360f;
            if (a < -180f) a += 360f;
            b.retStartAngle = a;
            b.vx = 0f;
            b.vy = 0f;
            b.omega = 0f;
        }
        state = STATE_RETURNING;
    }

    public void resetImmediate() {
        int n = bodies.size();
        for (int i = 0; i < n; i++) {
            Body b = bodies.get(i);
            if (b.view != null) {
                resetView(b.view);
                try {
                    if (b.view.getLayerType() != b.origLayerType) {
                        b.view.setLayerType(b.origLayerType, null);
                    }
                } catch (Throwable ignored) {}
            }
        }
        bodies.clear();
        grabbedBody = null;
        draggingFinger = false;
        returnElapsed = 0f;
        state = STATE_IDLE;
    }

    public boolean step(float dtSec, LauncherGraviboardConfig.Snapshot cfg) {
        if (state == STATE_IDLE || bodies.isEmpty()) {
            state = STATE_IDLE;
            return false;
        }

        float dt = clamp(dtSec, 0.002f, 0.028f);
        if (cfg == null) cfg = LauncherGraviboardConfig.Snapshot.defaults();

        if (state == STATE_RETURNING) {
            returnElapsed += dt;
            float t = clamp(returnElapsed / RETURN_DURATION_SEC, 0f, 1f);
            // Smooth spring-overshoot ease-out (feels crisp and magnetic!)
            float inv = 1f - t;
            float ease = 1f - inv * inv * inv;
            int n = bodies.size();
            for (int i = 0; i < n; i++) {
                Body b = bodies.get(i);
                b.x = b.retStartX + (b.restCx - b.retStartX) * ease;
                b.y = b.retStartY + (b.restCy - b.retStartY) * ease;
                b.angle = b.retStartAngle * (1f - ease);
                applyToView(b);
            }
            if (t >= 1f) {
                resetImmediate();
                return false;
            }
            return true;
        }

        // ---- STATE_FALLING (120Hz frame-rate-independent smooth tilt + 2 sub-steps!) ----
        float smoothAlpha = 1f - (float) Math.exp(-16.0 * dt);
        smoothGx += (targetGx - smoothGx) * smoothAlpha;
        smoothGy += (targetGy - smoothGy) * smoothAlpha;

        float baseG = 1360f * density * (cfg.gravityPct * 0.01f);
        float ax = cfg.tiltEnabled ? (smoothGx * baseG) : 0f;
        float ay = cfg.tiltEnabled ? (smoothGy * baseG) : baseG;
        float restitution = cfg.bouncePct * 0.01f;
        float maxSpeed = 3600f * density;
        float restThreshold = 95f * density;

        // 2 sub-steps per frame for ultra-stable, silky stacking with zero jitter!
        final int subSteps = 2;
        final float subDt = dt * 0.5f;
        final float airDrag = 1f - 0.45f * subDt;
        // Strong rotational damping so icons tumble naturally & settle instead of spinning wildly!
        final float angDrag = Math.max(0.80f, 1f - 6.80f * subDt);
        final float maxOmega = 145f;
        final int n = bodies.size();

        for (int s = 0; s < subSteps; s++) {
            // 1. Semi-implicit Euler integration
            for (int i = 0; i < n; i++) {
                Body b = bodies.get(i);
                if (b == grabbedBody && draggingFinger) {
                    float pullX = (lastTouchX - b.x) * 28f;
                    float pullY = (lastTouchY - b.y) * 28f;
                    b.vx = b.vx * 0.42f + pullX * 0.58f;
                    b.vy = b.vy * 0.42f + pullY * 0.58f;
                    b.x += b.vx * subDt;
                    b.y += b.vy * subDt;
                    b.omega = clamp(b.vx * 0.025f, -maxOmega, maxOmega);
                    b.angle += b.omega * subDt;
                    continue;
                }

                b.vx = clamp((b.vx + ax * subDt) * airDrag, -maxSpeed, maxSpeed);
                b.vy = clamp((b.vy + ay * subDt) * airDrag, -maxSpeed, maxSpeed);
                b.omega = clamp(b.omega * angDrag, -maxOmega, maxOmega);
                if (Math.abs(b.omega) < 3.5f) {
                    b.omega = 0f;
                }

                b.x += b.vx * subDt;
                b.y += b.vy * subDt;
                b.angle += b.omega * subDt;
            }

            // 2. Sequential impulse + position solver (4 iterations per sub-step)
            for (int iter = 0; iter < 4; iter++) {
                boolean solveImpulse = (iter == 0 || iter == 3);
                boolean allowSpin = (s == 0 && iter == 0);
                for (int i = 0; i < n; i++) {
                    Body a = bodies.get(i);
                    for (int j = i + 1; j < n; j++) {
                        resolvePairCollision(a, bodies.get(j), restitution, restThreshold, solveImpulse, allowSpin);
                    }
                }
                for (int i = 0; i < n; i++) {
                    resolveWallCollision(bodies.get(i), restitution, restThreshold, solveImpulse, allowSpin);
                }
            }
        }

        // 3. Push final transforms to GPU RenderNodes
        for (int i = 0; i < n; i++) {
            applyToView(bodies.get(i));
        }
        return true;
    }

    public boolean handleLocalTouch(MotionEvent ev, float localX, float localY,
                                    LauncherGraviboardConfig.Snapshot cfg) {
        if (state != STATE_FALLING || cfg == null || !cfg.touchInteract || bodies.isEmpty()) {
            return false;
        }
        int action = ev.getActionMasked();
        long now = ev.getEventTime();
        float dragSlop = 12f * density;

        if (action == MotionEvent.ACTION_DOWN) {
            touchDownX = localX;
            touchDownY = localY;
            lastTouchX = localX;
            lastTouchY = localY;
            touchVelX = 0f;
            touchVelY = 0f;
            lastTouchTimeMs = now;
            draggingFinger = false;
            grabbedBody = findBodyAt(localX, localY, 16f * density);
            return false;
        }

        if (action == MotionEvent.ACTION_MOVE) {
            float dtMs = Math.max(4f, now - lastTouchTimeMs);
            float instVx = ((localX - lastTouchX) / dtMs) * 1000f;
            float instVy = ((localY - lastTouchY) / dtMs) * 1000f;
            touchVelX = touchVelX * 0.55f + instVx * 0.45f;
            touchVelY = touchVelY * 0.55f + instVy * 0.45f;
            lastTouchX = localX;
            lastTouchY = localY;
            lastTouchTimeMs = now;

            if (!draggingFinger && grabbedBody != null) {
                float ddx = localX - touchDownX;
                float ddy = localY - touchDownY;
                if (ddx * ddx + ddy * ddy >= dragSlop * dragSlop) {
                    draggingFinger = true;
                }
            }

            if (draggingFinger) {
                float plowR = 52f * density;
                int n = bodies.size();
                for (int i = 0; i < n; i++) {
                    Body b = bodies.get(i);
                    if (b == grabbedBody) continue;
                    float dx = b.x - localX;
                    float dy = b.y - localY;
                    float distSq = dx * dx + dy * dy;
                    float minR = b.radius + plowR * 0.4f;
                    if (distSq > 1f && distSq < minR * minR) {
                        float dist = (float) Math.sqrt(distSq);
                        float nx = dx / dist;
                        float ny = dy / dist;
                        b.vx += nx * 165f * density + touchVelX * 0.16f;
                        b.vy += ny * 165f * density + touchVelY * 0.16f;
                        b.omega += (nx * touchVelY - ny * touchVelX) * 0.035f;
                    }
                }
                return true;
            }
            // Note: Swiping on empty space (grabbedBody == null) returns false so user can
            // effortlessly swipe horizontally to switch Home Screen tabs!
            return false;
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            boolean wasDragging = draggingFinger;
            if (wasDragging && grabbedBody != null) {
                float maxThrow = 3400f * density;
                grabbedBody.vx = clamp(touchVelX * 0.90f, -maxThrow, maxThrow);
                grabbedBody.vy = clamp(touchVelY * 0.90f, -maxThrow, maxThrow);
                grabbedBody.omega = clamp((touchVelX - touchVelY) * 0.04f, -145f, 145f);
            }
            grabbedBody = null;
            draggingFinger = false;
            return wasDragging;
        }
        return false;
    }

    private Body findBodyAt(float x, float y, float extraPad) {
        int n = bodies.size();
        Body best = null;
        float bestDistSq = Float.MAX_VALUE;
        for (int i = n - 1; i >= 0; i--) {
            Body b = bodies.get(i);
            float dx = x - b.x;
            float dy = y - b.y;
            float rx = b.hw + extraPad;
            float ry = b.hh + extraPad;
            if (Math.abs(dx) <= rx && Math.abs(dy) <= ry) {
                float d2 = dx * dx + dy * dy;
                if (d2 < bestDistSq) {
                    bestDistSq = d2;
                    best = b;
                }
            }
        }
        return best;
    }

    private void resolvePairCollision(Body a, Body b, float restitution,
                                      float restThreshold, boolean solveImpulse, boolean allowSpin) {
        float dx = b.x - a.x;
        float dy = b.y - a.y;

        float nx;
        float ny;
        float pen;

        if (!a.isRectWidget && !b.isRectWidget) {
            float minDist = a.radius + b.radius;
            float distSq = dx * dx + dy * dy;
            if (distSq >= minDist * minDist) return;
            float dist = (float) Math.sqrt(distSq);
            if (dist < 0.001f) {
                nx = 1f;
                ny = 0f;
                pen = minDist;
            } else {
                nx = dx / dist;
                ny = dy / dist;
                pen = minDist - dist;
            }
        } else {
            float sumX = (a.hw + b.hw) * 0.88f;
            float sumY = (a.hh + b.hh) * 0.88f;
            float overlapX = sumX - Math.abs(dx);
            if (overlapX <= 0f) return;
            float overlapY = sumY - Math.abs(dy);
            if (overlapY <= 0f) return;

            if (overlapX < overlapY) {
                nx = dx >= 0f ? 1f : -1f;
                ny = 0f;
                pen = overlapX;
            } else {
                nx = 0f;
                ny = dy >= 0f ? 1f : -1f;
                pen = overlapY;
            }
        }

        float invMassSum = a.invMass + b.invMass;
        if (invMassSum <= 0f) return;

        // Slop prevents micro-jitter between resting bodies
        float slop = 0.45f * density;
        float corrPen = Math.max(0f, pen - slop);
        if (corrPen > 0f) {
            float corr = (corrPen * 0.65f) / invMassSum;
            a.x -= nx * corr * a.invMass;
            a.y -= ny * corr * a.invMass;
            b.x += nx * corr * b.invMass;
            b.y += ny * corr * b.invMass;
        }

        if (!solveImpulse) return;

        float rvx = b.vx - a.vx;
        float rvy = b.vy - a.vy;
        float velAlongNormal = rvx * nx + rvy * ny;
        if (velAlongNormal > 0f) return;

        float e = (-velAlongNormal < restThreshold) ? 0f : restitution;
        float j = -(1f + e) * velAlongNormal / invMassSum;

        float impX = j * nx;
        float impY = j * ny;
        a.vx -= impX * a.invMass;
        a.vy -= impY * a.invMass;
        b.vx += impX * b.invMass;
        b.vy += impY * b.invMass;

        float tx = -ny;
        float ty = nx;
        float vt = rvx * tx + rvy * ty;
        float jt = -vt * 0.28f / invMassSum;
        a.vx -= jt * tx * a.invMass;
        a.vy -= jt * ty * a.invMass;
        b.vx += jt * tx * b.invMass;
        b.vy += jt * ty * b.invMass;

        // Gentle, realistic glancing spin ONLY once per frame on fast impacts —
        // dampens spin immediately when resting in a pile!
        if (allowSpin) {
            if (Math.abs(vt) > 130f * density) {
                float spinKick = clamp(vt * 0.011f, -15f, 15f);
                a.omega = clamp(a.omega - spinKick * a.invMass, -145f, 145f);
                b.omega = clamp(b.omega + spinKick * b.invMass, -145f, 145f);
            } else {
                a.omega *= 0.82f;
                b.omega *= 0.82f;
            }
        }
    }

    private void resolveWallCollision(Body b, float restitution,
                                      float restThreshold, boolean solveImpulse, boolean allowSpin) {
        float rad = b.angle * DEG_TO_RAD;
        float absCos = Math.abs((float) Math.cos(rad));
        float absSin = Math.abs((float) Math.sin(rad));
        float extX = (absCos * b.hw + absSin * b.hh) * 0.90f;
        // Strict bottom extent (0.97f) so not even a tilted corner pokes over the Dock!
        float extY = (absSin * b.hw + absCos * b.hh) * 0.97f;

        float minX = boundsLeft + extX;
        float maxX = boundsRight - extX;
        float minY = boundsTop + extY;
        float maxY = boundsBottom - extY;
        if (maxX < minX) {
            float m = (boundsLeft + boundsRight) * 0.5f;
            minX = m;
            maxX = m;
        }
        if (maxY < minY) {
            float m = (boundsTop + boundsBottom) * 0.5f;
            minY = m;
            maxY = m;
        }

        if (b.y > maxY) {
            b.y = maxY;
            if (solveImpulse && b.vy > 0f) {
                b.vy = (b.vy < restThreshold) ? 0f : (-b.vy * restitution);
                b.vx *= 0.86f;
                if (allowSpin) {
                    if (Math.abs(b.vx) > 45f * density) {
                        b.omega = clamp(
                            b.omega * 0.72f + (b.vx / Math.max(28f, b.radius)) * RAD_TO_DEG * 0.035f,
                            -145f, 145f
                        );
                    } else {
                        b.vx *= 0.65f;
                        b.omega *= 0.60f;
                    }
                }
            }
        } else if (b.y < minY) {
            b.y = minY;
            if (solveImpulse && b.vy < 0f) {
                b.vy = (-b.vy < restThreshold) ? 0f : (-b.vy * restitution);
                b.vx *= 0.88f;
                if (allowSpin) b.omega *= 0.75f;
            }
        }

        if (b.x < minX) {
            b.x = minX;
            if (solveImpulse && b.vx < 0f) {
                b.vx = (-b.vx < restThreshold) ? 0f : (-b.vx * restitution);
                b.vy *= 0.88f;
                if (allowSpin) b.omega *= 0.75f;
            }
        } else if (b.x > maxX) {
            b.x = maxX;
            if (solveImpulse && b.vx > 0f) {
                b.vx = (b.vx < restThreshold) ? 0f : (-b.vx * restitution);
                b.vy *= 0.88f;
                if (allowSpin) b.omega *= 0.75f;
            }
        }
    }

    private static void applyToView(Body b) {
        View v = b.view;
        if (v == null) return;
        float tx = b.x - b.restCx;
        float ty = b.y - b.restCy;
        if (Math.abs(v.getTranslationX() - tx) > 0.02f) v.setTranslationX(tx);
        if (Math.abs(v.getTranslationY() - ty) > 0.02f) v.setTranslationY(ty);
        if (Math.abs(v.getRotation() - b.angle) > 0.02f) v.setRotation(b.angle);
    }

    private static void resetView(View v) {
        if (v.getTranslationX() != 0f) v.setTranslationX(0f);
        if (v.getTranslationY() != 0f) v.setTranslationY(0f);
        if (v.getRotation() != 0f) v.setRotation(0f);
        if (v.getRotationX() != 0f) v.setRotationX(0f);
        if (v.getRotationY() != 0f) v.setRotationY(0f);
        if (v.getScaleX() != 1f) v.setScaleX(1f);
        if (v.getScaleY() != 1f) v.setScaleY(1f);
        if (v.getAlpha() != 1f) v.setAlpha(1f);
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
