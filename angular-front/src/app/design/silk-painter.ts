import { SILK_FRAGMENT, SILK_VERTEX } from './silk-shaders';

export interface SilkOptions {
  time: number;
  flow: number;
  open: number;
  palette: readonly string[];
  layers: number[];
  // Position x et y du ruban, puis son inclinaison horizontale et verticale
  shape: number[];
  wide: number;
  pull: number[];
  ground?: string;
}

const LENGTH_STEPS = 900;
const WIDTH_STEPS = 40;
const UNIFORMS = ['size', 'pull', 'shape', 'time', 'flow', 'layer', 'open', 'wide', 'tint'];

export class SilkPainter {
  private canvas = document.createElement('canvas');
  private gl = this.canvas.getContext('webgl', { antialias: true });
  private uniforms: Record<string, WebGLUniformLocation | null> = {};

  constructor() {
    const { gl, canvas } = this;
    if (!gl) return;
    this.prepare(gl);
    // Le navigateur peut couper WebGL, par exemple pendant une mise en veille
    canvas.addEventListener('webglcontextlost', (event) => event.preventDefault());
    canvas.addEventListener('webglcontextrestored', () => this.prepare(gl));
  }

  get ready() {
    return !!this.gl && !this.gl.isContextLost();
  }

  paint(target: HTMLCanvasElement, options: SilkOptions) {
    const context = target.getContext('2d');
    const { width, height } = target;
    if (!context || !width || !height) return;

    context.clearRect(0, 0, width, height);
    if (options.ground) {
      context.fillStyle = options.ground;
      context.fillRect(0, 0, width, height);
    }
    if (!this.gl || !this.ready) return;
    this.draw(this.gl, width, height, options);
    context.drawImage(this.canvas, 0, this.canvas.height - height, width, height, 0, 0, width, height);
  }

  private draw(gl: WebGLRenderingContext, width: number, height: number, options: SilkOptions) {
    // Le ruban et la carte partagent ce canvas : le redimensionner à chaque image ferait saccader l'animation
    if (this.canvas.width < width) this.canvas.width = width;
    if (this.canvas.height < height) this.canvas.height = height;
    gl.viewport(0, 0, width, height);
    gl.clearColor(0, 0, 0, 0);
    gl.clear(gl.COLOR_BUFFER_BIT);
    gl.uniform2f(this.uniforms['size'], width, height);
    gl.uniform2fv(this.uniforms['pull'], options.pull);
    gl.uniform4fv(this.uniforms['shape'], options.shape);
    gl.uniform1f(this.uniforms['time'], options.time);
    gl.uniform1f(this.uniforms['flow'], options.flow);
    gl.uniform1f(this.uniforms['open'], options.open);
    gl.uniform1f(this.uniforms['wide'], options.wide);
    gl.uniform3fv(this.uniforms['tint'], options.palette.flatMap(toRgb).map((value) => value / 255));
    for (const layer of options.layers) {
      gl.uniform1f(this.uniforms['layer'], layer);
      gl.drawElements(gl.TRIANGLES, LENGTH_STEPS * WIDTH_STEPS * 6, gl.UNSIGNED_SHORT, 0);
    }
  }

  private prepare(gl: WebGLRenderingContext) {
    const program = gl.createProgram();
    for (const [type, source] of [
      [gl.VERTEX_SHADER, SILK_VERTEX],
      [gl.FRAGMENT_SHADER, SILK_FRAGMENT],
    ] as const) {
      const shader = gl.createShader(type)!;
      gl.shaderSource(shader, source);
      gl.compileShader(shader);
      gl.attachShader(program, shader);
    }
    gl.linkProgram(program);
    gl.useProgram(program);

    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
    gl.bufferData(gl.ARRAY_BUFFER, gridPoints(), gl.STATIC_DRAW);
    gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, gl.createBuffer());
    gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, gridTriangles(), gl.STATIC_DRAW);
    const point = gl.getAttribLocation(program, 'a');
    gl.enableVertexAttribArray(point);
    gl.vertexAttribPointer(point, 2, gl.FLOAT, false, 0, 0);
    gl.enable(gl.BLEND);
    gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    UNIFORMS.forEach((name) => (this.uniforms[name] = gl.getUniformLocation(program, name)));
  }
}

export function toRgb(color: string) {
  return [1, 3, 5].map((start) => parseInt(color.slice(start, start + 2), 16));
}

function gridPoints() {
  const points: number[] = [];
  for (let i = 0; i <= LENGTH_STEPS; i++) {
    for (let j = 0; j <= WIDTH_STEPS; j++) points.push(i / LENGTH_STEPS, (j / WIDTH_STEPS) * 2 - 1);
  }
  return new Float32Array(points);
}

function gridTriangles() {
  const indexes: number[] = [];
  for (let i = 0; i < LENGTH_STEPS; i++) {
    for (let j = 0; j < WIDTH_STEPS; j++) {
      const here = i * (WIDTH_STEPS + 1) + j;
      const next = here + WIDTH_STEPS + 1;
      indexes.push(here, next, here + 1, here + 1, next, next + 1);
    }
  }
  return new Uint16Array(indexes);
}
