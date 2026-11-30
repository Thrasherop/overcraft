package dev.overcraft.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.overcraft.client.effect.Fx;
import dev.overcraft.client.effect.KirikoFx;
import dev.overcraft.entity.KunaiEntity;
import dev.overcraft.entity.OfudaEntity;
import dev.overcraft.entity.OwProjectile;
import dev.overcraft.entity.SuzuEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * A hero's projectile as its Overwatch model (hero_models/projectile_<name>.glb in the local asset pack), its long
 * axis pointed along its flight. Without the model: the item sprite, as Minecraft draws thrown items.
 */
public class ProjectileModelRenderer<T extends OwProjectile> extends ThrownItemRenderer<T> {
	public static class State extends ThrownItemRenderState {
		float yRot;
		float xRot;
		HeroModels.@Nullable Loaded loaded;
		/** Its flight effect is its look (Lúcio's round: no model, all glow and rings). */
		boolean drawnByEffect;
		/** Seconds since it was thrown, for its tumble. */
		float age;
		/** The face it's set down on (SurfaceStuck), or null while it flies. */
		net.minecraft.core.@Nullable Direction face;
		float height;
	}

	/** Per model: its rest skin and the turn that lays its longest side along +Z. */
	private record Prepared(Matrix4f[] skin, Quaternionf align) {
	}

	private static final Map<SkinnedModel, Prepared> PREPARED = new java.util.WeakHashMap<>(); // weak: freed models go (#166)

	private final String model;
	private final boolean flip;
	private final float modelScale;
	private final boolean effectOnly;
	/** Its tumble in degrees a second, about its own side axis; and whether it keeps its own up instead of its longest side along its flight. */
	private float tumble;
	private boolean upright;

	/** {@code flip}: the model's tip points the other way along its long side. */
	public ProjectileModelRenderer(EntityRendererProvider.Context context, String model, float spriteScale, boolean flip) {
		this(context, model, spriteScale, flip, 1, false);
	}

	/**
	 * {@code modelScale}: drawn this much larger than the model. {@code effectOnly}: with the local pack, no model at all,
	 * its flight effect is its look (the ofuda: Overwatch draws a thrown one as a glowing talisman, not the paper model
	 * in her hand).
	 */
	public ProjectileModelRenderer(EntityRendererProvider.Context context, String model, float spriteScale, boolean flip,
								   float modelScale, boolean effectOnly) {
		super(context, spriteScale, true);
		this.model = model;
		this.flip = flip;
		this.modelScale = modelScale;
		this.effectOnly = effectOnly;
	}

	/**
	 * A tumble in degrees a second. D: STUProjectileVisualComponent's {@code m_CC568D8C} on the thrown entities only (beacon 1575 -720,
	 * Ana's 1426 -720, Suzu 3FD3 200, Sigma's 18B7 500): its role M from what holds it; which axis isn't in the field, ours.
	 */
	public ProjectileModelRenderer<T> tumbling(float degreesPerSecond) {
		tumble = degreesPerSecond;
		return this;
	}

	/** Keeps the model's own up and front (round things: the owner's frame 2 shows the beacon's eye on top, its legs below) (measured from the owner's frame). */
	public ProjectileModelRenderer<T> upright() {
		upright = true;
		return this;
	}

	/**
	 * Your own projectile, in first person, isn't drawn while it's still at your eye (#151, the owner: "for the first frame
	 * of shooting kunai, the kunai is super big on the screen"): the server launches it from the eye, so its first frame
	 * was the model inside the camera. Minecraft's thrown items had the same rule (not drawn for two ticks within 3.5 m
	 * of the camera); ours applies it to your own only.
	 */
	@Override
	public boolean shouldRender(T entity, net.minecraft.client.renderer.culling.Frustum culler, double camX, double camY,
								double camZ, float partialTicks) {
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		if (entity.tickCount < 2 && entity.getOwner() != null && entity.getOwner() == mc.getCameraEntity()
			&& mc.options.getCameraType().isFirstPerson() && entity.distanceToSqr(camX, camY, camZ) < 3.5 * 3.5) {
			return false;
		}
		return super.shouldRender(entity, culler, camX, camY, camZ, partialTicks);
	}

	@Override
	public ThrownItemRenderState createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(T entity, ThrownItemRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		State s = (State) state;
		s.yRot = entity.getYRot(partialTicks);
		s.xRot = entity.getXRot(partialTicks);
		s.age = (entity.tickCount + partialTicks) / 20f;
		s.face = entity instanceof dev.overcraft.entity.SurfaceStuck stuck ? stuck.stuckFace() : null;
		s.height = entity.getBbHeight();
		// "=name": a hero model by its own name (Sigma's rock, sigma_rock), else projectile_<name>
		s.loaded = HeroModels.get(model.startsWith("=") ? model.substring(1) : "projectile_" + model);
		// the flight effects (trail, glow, sparkles), fed with where it is this frame
		Vec3 at = entity.getPosition(partialTicks);
		float dt = Fx.since(entity.getId());
		switch (entity) {
			case OfudaEntity ofuda -> KirikoFx.ofudaFlight(ofuda.getId(), at, ofuda.homing(), KirikoFx.enemyOf(ofuda.getOwner()));
			case KunaiEntity kunai -> KirikoFx.kunaiFlight(kunai.getId(), at, dt, KirikoFx.enemyOf(kunai.getOwner()));
			case dev.overcraft.entity.PulseBombEntity bomb -> dev.overcraft.client.effect.TracerFx.bombFlight(bomb.getId(), at,
				bomb.tickCount / 20f, KirikoFx.enemyOf(bomb.getOwner()));
			case dev.overcraft.entity.CaptiveSunEntity sun -> dev.overcraft.client.effect.IllariFx.ballFlight(sun.getId(), at);
			case dev.overcraft.entity.DvaMissileEntity missile -> dev.overcraft.client.effect.DvaFx.missileFlight(missile.getId(), at,
				missile.getDeltaMovement(), dt, KirikoFx.enemyOf(missile.getOwner()));
			// Torbjorn's: the slag (2509) and his rivets and pellets (2653 / 1865) are their effects (no models in his data)
			case dev.overcraft.entity.SlagEntity slag -> s.drawnByEffect = dev.overcraft.client.effect.TorbjornFx.slagFlight(slag.getId(), at,
				slag.getDeltaMovement(), dt, KirikoFx.enemyOf(slag.getOwner()));
			case dev.overcraft.entity.RivetEntity rivet -> s.drawnByEffect = dev.overcraft.client.effect.TorbjornFx.rivetFlight(rivet.getId(),
				at, rivet.getDeltaMovement(), s.age, dt, rivet.pellet(), KirikoFx.enemyOf(rivet.getOwner()));
			// Cassidy's Flashbang: its model and its ribbons 0600
			case dev.overcraft.entity.FlashbangEntity flash -> dev.overcraft.client.effect.CassidyFx.flashFlight(flash.getId(), at);
			// Pharah's: her rockets (0078), Concussive Blast (0132), Barrage's and Salvo's mini-rockets (0080) around their model 084C
			case dev.overcraft.entity.PharahRocketEntity rocket -> dev.overcraft.client.effect.PharahFx.rocketFlight(rocket.getId(), at,
				rocket.getDeltaMovement(), dt, rocket.kind(), KirikoFx.enemyOf(rocket.getOwner()));
			case SuzuEntity suzu -> KirikoFx.suzuFlight(suzu.getId(), at, dt, KirikoFx.enemyOf(suzu.getOwner()));
			case dev.overcraft.entity.SonicEntity sonic -> s.drawnByEffect = dev.overcraft.client.effect.LucioFx.sonicFlight(
				sonic.getId(), at, sonic.getDeltaMovement(), dt, KirikoFx.enemyOf(sonic.getOwner()));
			case dev.overcraft.entity.BlasterShotEntity shot -> s.drawnByEffect = dev.overcraft.client.effect.MercyFx.shotFlight(
				shot.getId(), at, shot.getOwner());
			case dev.overcraft.entity.RailgunShotEntity shot -> s.drawnByEffect = dev.overcraft.client.effect.SojournFx.roundFlight(
				shot.getId(), at, shot.getOwner());
			case dev.overcraft.entity.DisruptorShotEntity shot -> s.drawnByEffect = dev.overcraft.client.effect.SojournFx.disruptorFlight(
				shot.getId(), at, shot.getOwner());
			// Lifeweaver's: the blossom and the thorns are their effects; the thrown egg its model and a trail
			case dev.overcraft.entity.BlossomEntity blossom -> s.drawnByEffect = dev.overcraft.client.effect.LifeweaverFx.blossomFlight(
				blossom, at, dt);
			case dev.overcraft.entity.ThornEntity thorn -> s.drawnByEffect = dev.overcraft.client.effect.LifeweaverFx.thornFlight(thorn, at);
			case dev.overcraft.entity.PetalThrowEntity egg -> dev.overcraft.client.effect.LifeweaverFx.eggFlight(egg, at, dt);
			case dev.overcraft.entity.PawEntity paw -> s.drawnByEffect = dev.overcraft.client.effect.JetpackCatFx.pawFlight(
				paw.getId(), at, paw.getDeltaMovement(), paw.centre(), paw.getOwner(), KirikoFx.enemyOf(paw.getOwner()),
				paw.getOwner() == net.minecraft.client.Minecraft.getInstance().player
					&& net.minecraft.client.Minecraft.getInstance().options.getCameraType().isFirstPerson());
			// Sigma's: the spheres are their effect (2BDE: no model in his data); the rock its model C5CA and its flight 2D99
			case dev.overcraft.entity.HypersphereEntity sphere -> s.drawnByEffect = dev.overcraft.client.effect.SigmaFx.sphereFlight(
				sphere.getId(), at, sphere.getDeltaMovement(), dt, sphere.getOwner());
			case dev.overcraft.entity.AccretionEntity rock -> dev.overcraft.client.effect.SigmaFx.rockFlight(rock.getId(), at, dt,
				rock.getOwner());
			// Cyberspace's 7763 has no model (sombra-effects): the cube is its effect (SombraFx.tick), and no shard with it (it fell back to the item)
			case dev.overcraft.entity.CyberspaceEntity cube -> s.drawnByEffect = dev.overcraft.client.effect.EffectArt.get("sombra_cube_glow",
				dev.overcraft.client.effect.EffectArt.Palette.SOMBRA_CYBER_CUBE, false) != null;
			// Junkrat's: the frag's and the bombs' flight (051B / 1792), the mine's blinks (156A), the trap's ribbon and chain (6705 /
			// 16D5) beside their models (JunkratFx)
			case dev.overcraft.entity.FragEntity frag -> dev.overcraft.client.effect.JunkratFx.fragFlight(frag, at, dt,
				KirikoFx.enemyOf(frag.getOwner()));
			case dev.overcraft.entity.ConcussionMineEntity mine -> dev.overcraft.client.effect.JunkratFx.mineFlight(mine, at,
				KirikoFx.enemyOf(mine.getOwner()));
			case dev.overcraft.entity.SteelTrapEntity trap -> dev.overcraft.client.effect.JunkratFx.trapFlight(trap, at,
				KirikoFx.enemyOf(trap.getOwner()));
			// Ashe's stick: its fuse in flight (25C7) and lit on the ground (25C8) (AsheFx)
			case dev.overcraft.entity.DynamiteEntity stick -> dev.overcraft.client.effect.AsheFx.dynamite(stick, at,
				KirikoFx.enemyOf(stick.getOwner()));
			// Moira's Biotic Orb: all of it is its effect (1F91 / 1F92 and the tendrils to whoever is in its reach, MoiraFx)
			case dev.overcraft.entity.BioticOrbEntity orb -> {
				s.drawnByEffect = true;
				dev.overcraft.client.effect.MoiraFx.orb(orb, orb.heal(), dev.overcraft.client.ClientMoira.orbTargets(orb),
					KirikoFx.enemyOf(orb.getOwner()));
			}
			// Widowmaker's: the claw's rope (beam 0277 / 33C5) and the mine's look (WidowmakerFx)
			case dev.overcraft.entity.GrappleHookEntity hook -> dev.overcraft.client.effect.WidowmakerFx.hook(hook, at,
				KirikoFx.enemyOf(hook.getOwner()));
			case dev.overcraft.entity.VenomMineEntity mine -> dev.overcraft.client.effect.WidowmakerFx.mine(mine, at,
				KirikoFx.enemyOf(mine.getOwner()));
			default -> {
			}
		}
	}

	@Override
	public void submit(ThrownItemRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		State s = (State) state;
		HeroModels.Loaded loaded = s.loaded;
		if (loaded == null) {
			if (!s.drawnByEffect) {
				super.submit(state, poseStack, collector, camera);
			}
			return;
		}
		if (effectOnly) {
			// drawn by its flight effect alone (KirikoFx)
			return;
		}
		Prepared p = PREPARED.computeIfAbsent(loaded.model(), ProjectileModelRenderer::prepare);
		poseStack.pushPose();
		if (s.face != null) {
			// set down (#154, the owner: the trap on the ground "is like sideways", the mine "in a weird tilt"): its own up along
			// the face's normal, not its longest side along the way it flew. On the ground it keeps the heading it flew in; on a
			// wall its front points down the wall. A wall's mine sits half its height down and 0.1 m out (the entity), so it's
			// drawn back on the face
			if (s.face == net.minecraft.core.Direction.UP) {
				poseStack.rotateDegrees(Axis.YP, s.yRot);
			} else {
				Vec3 n = Vec3.atLowerCornerOf(s.face.getUnitVec3i());
				poseStack.translate(-n.x * 0.1, s.height / 2, -n.z * 0.1);
				poseStack.rotateDegrees(Axis.YP, (float) Math.toDegrees(Math.atan2(n.x, n.z)));
				poseStack.rotateDegrees(Axis.XP, s.face == net.minecraft.core.Direction.DOWN ? 180 : 90);
			}
			if (modelScale != 1) {
				poseStack.scale(modelScale, modelScale, modelScale);
			}
			HeroModelRenderer.submitModel(loaded, p.skin(), poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY,
				java.util.Set.of(), false, false);
			poseStack.popPose();
			return;
		}
		// yaw then pitch take +Z onto the flight direction (yRot = atan2(vx, vz), xRot = atan2(vy, horizontal))
		poseStack.rotateDegrees(Axis.YP, s.yRot);
		poseStack.rotateDegrees(Axis.XP, -s.xRot);
		if (modelScale != 1) {
			poseStack.scale(modelScale, modelScale, modelScale);
		}
		if (flip) {
			poseStack.rotateDegrees(Axis.YP, 180);
		}
		if (tumble != 0) {
			poseStack.rotateDegrees(Axis.XP, tumble * s.age);
		}
		if (!upright) {
			poseStack.mulPose(new Matrix4f().rotation(p.align()));
		}
		// no back-face culling (a talisman is a thin card seen from either side), and not a hero's stowed prop
		HeroModelRenderer.submitModel(loaded, p.skin(), poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY,
			java.util.Set.of(), false, false);
		poseStack.popPose();
	}

	private static Prepared prepare(SkinnedModel model) {
		Skeleton.Pose rest = new Skeleton.Pose(model.nodeNames.length).rest(model);
		// props sit scaled to nothing in a model's rest pose (the clips that hold them scale them up): a thrown one is
		// shown at full size. Drawn at rest, every projectile model collapsed to a point and only its glow showed (the
		// fifth critique: no paper on the ofuda)
		for (Vector3f scale : rest.s) {
			if (Math.abs(scale.x) < 1.0E-3f && Math.abs(scale.y) < 1.0E-3f && Math.abs(scale.z) < 1.0E-3f) {
				scale.set(1);
			}
		}
		Matrix4f[] skin = Skeleton.skin(model, rest, -1, null);
		Vector3f lo = new Vector3f(Float.MAX_VALUE), hi = new Vector3f(-Float.MAX_VALUE);
		for (SkinnedModel.Piece piece : model.pieces) {
			float[] pos = piece.pos();
			for (int v = 0; v < piece.vertexCount(); v++) {
				Vector3f at = skin[piece.joint4()[v * 4]].transformPosition(pos[v * 3], pos[v * 3 + 1], pos[v * 3 + 2], new Vector3f());
				lo.min(at);
				hi.max(at);
			}
		}
		Vector3f size = new Vector3f(hi).sub(lo);
		Vector3f center = new Vector3f(lo).add(hi).mul(0.5f);
		Quaternionf align = new Quaternionf();
		if (size.x >= size.y && size.x >= size.z) {
			align.rotateY((float) Math.toRadians(-90));
		} else if (size.y >= size.z) {
			align.rotateX((float) Math.toRadians(90));
		}
		// centre it on the entity: the model's own origin is where the hand holds it
		Matrix4f[] centred = new Matrix4f[skin.length];
		for (int i = 0; i < skin.length; i++) {
			centred[i] = new Matrix4f().translation(-center.x, -center.y, -center.z).mul(skin[i]);
		}
		return new Prepared(centred, align);
	}
}
