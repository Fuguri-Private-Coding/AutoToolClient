package fuguriprivatecoding.autotoolrecode.utils.rotation;

import fuguriprivatecoding.autotoolrecode.utils.math.MathUtils;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import org.joml.Vector2f;

@Setter
public class Rot {
	@Getter float yaw, pitch;

	public Rot() {
		yaw = 0;
		pitch = 0;
	}

    public Rot(float[] array) {
        this.yaw = array[0];
        this.pitch = array[1];
    }

	public Rot(float yaw, float pitch) {
		this.yaw = yaw;
		this.pitch = pitch;
	}

    public Vector2f toVec2f() {
        return new Vector2f(yaw, pitch);
    }

    public Vec3 toPolarVec() {
        return RotUtils.getVectorForRotation(this);
    }

    public Rot deltaTo(Rot end) {
        return new Rot(
            MathHelper.wrapDegree(end.getYaw() - yaw),
            end.getPitch() - pitch
        );
    }

	public Rot plus(Rot add) {
		return new Rot(
            this.yaw + add.yaw,
            this.pitch + add.pitch
        );
	}

	public Rot minus(Rot rot) {
		return new Rot(
            this.yaw - rot.yaw,
            this.pitch - rot.pitch
        );
	}

    public Rot multiplied(float factor) {
        return new Rot(
            yaw * factor,
            pitch * factor
        );
    }

    public Rot multiplied(Rot factor) {
        return new Rot(
            yaw * factor.yaw,
            pitch * factor.pitch
        );
    }

    public Rot limited(Rot speed) {
        return new Rot(
            Math.clamp(yaw, -speed.yaw, speed.yaw),
            Math.clamp(pitch, -speed.pitch, speed.pitch)
        );
    }

    public Rot divided(Rot factor) {
        return new Rot(
            yaw / factor.yaw,
            pitch / factor.pitch
        );
    }

    public Rot divided(float factor) {
        return new Rot(
            yaw / factor,
            pitch / factor
        );
    }

    public Rot lerp(Rot end, float deltaX, float deltaY) {
        return new Rot(
            MathHelper.lerp(deltaX, yaw, end.getYaw()),
            MathHelper.lerp(deltaY, pitch, end.getPitch())
        );
    }

    public Rot lerp(Rot end, float delta) {
        return lerp(end, delta, delta);
    }

    public Rot limitedLine(Rot speed) {
        return limited(normalized().abs().multiplied(speed));
    }

    public Rot normalized() {
        float length = lengthFloat();

        if (length == 0) {
            return new Rot();
        }

        return new Rot(
            yaw / length,
            pitch / length
        );
    }

    public Rot abs() {
        return new Rot(
            Math.abs(yaw),
            Math.abs(pitch)
        );
    }

    public float lengthFloat() {
        return (float) Math.hypot(this.yaw, this.pitch);
    }

    public double lengthDouble() {
        return Math.hypot(this.yaw, this.pitch);
    }

    public Rot copy() {
		return new Rot(
			yaw,
			Math.clamp(pitch, -90, 90)
		);
	}

    public Rot fixed() {
        final float gcd = RotUtils.getMouseGCD();
        return new Rot(
            (float) MathUtils.round(this.yaw, gcd),
            (float) MathUtils.round(this.pitch, gcd)
        );
    }
}
