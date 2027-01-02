// src/app/design/silk-shaders.ts
var SILK_VERTEX = `
attribute vec2 a;
varying vec2 p;
varying float face;
uniform vec2 size, pull;
uniform vec4 shape;
uniform float time, flow, layer, wide;
vec2 path(float u) {
  float s = u * 2.4 - 1.2;
  vec2 slope = vec2(shape.z, -shape.w), along = normalize(slope);
  vec2 wave = vec2(.2 * sin(s * 1.3 + time * .22 + layer * .5), .16 * sin(s * 1.7 - time * .18 + layer));
  // La vague agit surtout sur les c\xF4t\xE9s : si elle fait reculer le ruban, il se retourne et para\xEEt cass\xE9
  wave -= along * dot(wave, along) * .8;
  return shape.xy + s * slope + wave + pull * exp(-s * s * 2.2) * .16;
}
void main() {
  float u = a.x, v = a.y;
  vec2 c = path(u), d = normalize(path(u + .15) - path(u - .15)), n = vec2(-d.y, d.x);
  float base = .5 + layer * .55 + 1.5 * sin(u * 4.1 + time * .25 + layer * 1.3 + flow) , k = 1.7 + .7 * sin(u * 3. - time * .2 + layer);
  float w = wide * mix(.34, .62, smoothstep(0., 1., u)) * (1. - layer * .12);
  float off = w * (sin(base + k * v) - sin(base - k * .1)) / k * 1.6;
  vec2 q = c + n * off;
  face = cos(base + k * v);
  p = vec2(u, v);
  gl_Position = vec4(q.x * 2. * size.y / size.x - 1. , q.y * 2. - 1., 0., 1.);
}
`;
var SILK_FRAGMENT = `
precision highp float;
varying vec2 p;
varying float face;
uniform float time, flow, layer, open;
uniform vec3 tint[5];
float hash(float n) {
  return fract(sin(n * 91.7) * 4375.5);
}
float noise(float x) {
  float i = floor(x), f = fract(x);
  return mix(hash(i), hash(i + 1.), f * f * (3. - 2. * f));
}
void main() {
  float u = p.x, v = p.y, h = clamp(v * .5 + .5 + .16 * sin(u * 5. + time * .3 + flow) + layer * .08, 0., 1.) * 4.;
  vec3 c = mix(tint[0], tint[1], smoothstep(0., 1., h));
  c = mix(c, tint[2], smoothstep(1., 2., h));
  c = mix(c, tint[3], smoothstep(2., 3., h));
  c = mix(c, tint[4], smoothstep(3., 4., h));
  float thread = noise(v * 90. + u * 3.) * .6 + noise(v * 260. + u * 5.) * .4;
  float graze = 1. - abs(face);
  c += (thread - .5) * (.1 + .16 * graze);
  c = mix(c, vec3(1.), pow(graze, 5.) * .75);
  c = mix(c, mix(tint[2], tint[3], .45), smoothstep(.1, -1., face) * .5);
  float edge = smoothstep(1., .93, abs(v)), ends = smoothstep(0., .22, u) * smoothstep(1., .8, u) * smoothstep(u - .12, u, open * 1.14);
  float alpha = edge * ends * mix(.97, .74, layer * .5);
  gl_FragColor = vec4(clamp(c, 0., 1.) * alpha, alpha);
}
`;

// src/app/design/silk-painter.ts
var LENGTH_STEPS = 900;
var WIDTH_STEPS = 40;
var UNIFORMS = ["size", "pull", "shape", "time", "flow", "layer", "open", "wide", "tint"];
var SilkPainter = class {
  canvas = document.createElement("canvas");
  gl = this.canvas.getContext("webgl", { antialias: true });
  uniforms = {};
  constructor() {
    const { gl, canvas } = this;
    if (!gl) return;
    this.prepare(gl);
    canvas.addEventListener("webglcontextlost", (event) => event.preventDefault());
    canvas.addEventListener("webglcontextrestored", () => this.prepare(gl));
  }
  get ready() {
    return !!this.gl && !this.gl.isContextLost();
  }
  paint(target, options) {
    const context = target.getContext("2d");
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
  draw(gl, width, height, options) {
    if (this.canvas.width < width) this.canvas.width = width;
    if (this.canvas.height < height) this.canvas.height = height;
    gl.viewport(0, 0, width, height);
    gl.clearColor(0, 0, 0, 0);
    gl.clear(gl.COLOR_BUFFER_BIT);
    gl.uniform2f(this.uniforms["size"], width, height);
    gl.uniform2fv(this.uniforms["pull"], options.pull);
    gl.uniform4fv(this.uniforms["shape"], options.shape);
    gl.uniform1f(this.uniforms["time"], options.time);
    gl.uniform1f(this.uniforms["flow"], options.flow);
    gl.uniform1f(this.uniforms["open"], options.open);
    gl.uniform1f(this.uniforms["wide"], options.wide);
    gl.uniform3fv(this.uniforms["tint"], options.palette.flatMap(toRgb).map((value) => value / 255));
    for (const layer of options.layers) {
      gl.uniform1f(this.uniforms["layer"], layer);
      gl.drawElements(gl.TRIANGLES, LENGTH_STEPS * WIDTH_STEPS * 6, gl.UNSIGNED_SHORT, 0);
    }
  }
  prepare(gl) {
    const program = gl.createProgram();
    for (const [type, source] of [
      [gl.VERTEX_SHADER, SILK_VERTEX],
      [gl.FRAGMENT_SHADER, SILK_FRAGMENT]
    ]) {
      const shader = gl.createShader(type);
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
    const point = gl.getAttribLocation(program, "a");
    gl.enableVertexAttribArray(point);
    gl.vertexAttribPointer(point, 2, gl.FLOAT, false, 0, 0);
    gl.enable(gl.BLEND);
    gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    UNIFORMS.forEach((name) => this.uniforms[name] = gl.getUniformLocation(program, name));
  }
};
function toRgb(color) {
  return [1, 3, 5].map((start) => parseInt(color.slice(start, start + 2), 16));
}
function gridPoints() {
  const points = [];
  for (let i = 0; i <= LENGTH_STEPS; i++) {
    for (let j = 0; j <= WIDTH_STEPS; j++) points.push(i / LENGTH_STEPS, j / WIDTH_STEPS * 2 - 1);
  }
  return new Float32Array(points);
}
function gridTriangles() {
  const indexes = [];
  for (let i = 0; i < LENGTH_STEPS; i++) {
    for (let j = 0; j < WIDTH_STEPS; j++) {
      const here = i * (WIDTH_STEPS + 1) + j;
      const next = here + WIDTH_STEPS + 1;
      indexes.push(here, next, here + 1, here + 1, next, next + 1);
    }
  }
  return new Uint16Array(indexes);
}
export {
  SilkPainter,
  toRgb
};
