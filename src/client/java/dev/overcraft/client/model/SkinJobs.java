package dev.overcraft.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * A hero's pieces skinned and moved into the camera's space on other cores, between the frame's submit and its draw. Every frame
 * each hero's whole mesh is skinned on the CPU (HeroModelRenderer.emit): with five heroes close by that, and the move into the
 * pose's space, were about half of the render thread's model work (JFR, 2026-12-11: skinned 106, the move 89, the vertex write 149
 * of 535 samples), one core's work while the others idled. Submit (HeroModelRenderer.submitModel) starts a job per piece; the draw
 * callback waits for it and only writes the vertices. A job's arrays are kept and reused from the next frame on. Ours.
 */
public final class SkinJobs {
	private SkinJobs() {
	}

	/** Dev ("timing jobs off"): skinned in the draw callback, on the render thread, as before. */
	public static boolean enabled = true;
	/** Cores left to the render thread and Minecraft's own (chunk builds, the integrated server). */
	private static final int THREADS = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 3));
	private static final ExecutorService POOL = Executors.newFixedThreadPool(THREADS, run -> {
		Thread thread = new Thread(run, "Overcraft skinning");
		thread.setDaemon(true);
		return thread;
	});
	/** Render thread only: the jobs started this frame, and the ones free to start again. */
	private static final ArrayList<Job> LIVE = new ArrayList<>();
	private static final ArrayDeque<Job> FREE = new ArrayDeque<>();
	private static long frame = -1;

	/** One piece's vertices, posed: in the pose's space (q, qn), and whether each sits where a stowed prop is parked. */
	static final class Job implements Runnable {
		SkinnedModel.Piece piece;
		private Matrix4f[] skin;
		private PoseStack.Pose pose;
		private boolean prop;
		private float parkedSq;
		float[] q = new float[0];
		float[] qn = new float[0];
		boolean[] parked = new boolean[0];
		private Future<?> future;

		@Override
		public void run() {
			int n = piece.vertexCount();
			if (q.length < n * 3) {
				q = new float[n * 3 + n * 3 / 4];
				qn = new float[q.length];
			}
			if (prop && parked.length < n) {
				parked = new boolean[n + n / 4];
			}
			float[] pos = piece.pos();
			float[] normal = piece.normal();
			float[] weight = piece.weight4();
			int[] joint = piece.joint4();
			Matrix4f m4 = pose.pose();
			Vector3f t = new Vector3f();
			// HeroModelRenderer.skinned's sums, then emit's move into the pose's space, in one pass
			for (int v = 0; v < n; v++) {
				float px = pos[v * 3], py = pos[v * 3 + 1], pz = pos[v * 3 + 2];
				float nx = normal[v * 3], ny = normal[v * 3 + 1], nz = normal[v * 3 + 2];
				float ox = 0, oy = 0, oz = 0, qx = 0, qy = 0, qz = 0;
				for (int k = 0; k < 4; k++) {
					float w = weight[v * 4 + k];
					if (w <= 0) {
						continue;
					}
					Matrix4f m = skin[joint[v * 4 + k]];
					ox += w * (m.m00() * px + m.m10() * py + m.m20() * pz + m.m30());
					oy += w * (m.m01() * px + m.m11() * py + m.m21() * pz + m.m31());
					oz += w * (m.m02() * px + m.m12() * py + m.m22() * pz + m.m32());
					qx += w * (m.m00() * nx + m.m10() * ny + m.m20() * nz);
					qy += w * (m.m01() * nx + m.m11() * ny + m.m21() * nz);
					qz += w * (m.m02() * nx + m.m12() * ny + m.m22() * nz);
				}
				float len = (float) Math.sqrt(qx * qx + qy * qy + qz * qz);
				if (len > 1.0E-6f) {
					qx /= len;
					qy /= len;
					qz /= len;
				}
				if (prop) {
					parked[v] = ox * ox + oy * oy + oz * oz < parkedSq;
				}
				m4.transformPosition(ox, oy, oz, t);
				q[v * 3] = t.x;
				q[v * 3 + 1] = t.y;
				q[v * 3 + 2] = t.z;
				pose.transformNormal(qx, qy, qz, t);
				qn[v * 3] = t.x;
				qn[v * 3 + 1] = t.y;
				qn[v * 3 + 2] = t.z;
			}
		}

		boolean prop() {
			return prop;
		}

		/** Its vertices are ready (render thread). A job that failed is done here instead. */
		void await() {
			try {
				future.get();
			} catch (Exception e) {
				run();
			}
		}
	}

	/** Starts posing this piece (already the copy HeroLod picked) for the pose submitted now (render thread). */
	static Job start(SkinnedModel.Piece piece, Matrix4f[] skin, PoseStack.Pose pose, boolean prop, float parkedRadius) {
		long now = Minecraft.getInstance().getFrameTimeNs();
		if (now != frame) {
			// a new frame: last frame's jobs are drawn (or never will be), so their arrays can be filled again
			frame = now;
			for (Job job : LIVE) {
				job.await();
				job.skin = null;
				job.pose = null;
				FREE.add(job);
			}
			LIVE.clear();
		}
		Job job = FREE.isEmpty() ? new Job() : FREE.poll();
		job.piece = piece;
		job.skin = skin;
		job.pose = pose.copy();
		job.prop = prop;
		job.parkedSq = parkedRadius * parkedRadius;
		job.future = POOL.submit(job);
		LIVE.add(job);
		return job;
	}
}
