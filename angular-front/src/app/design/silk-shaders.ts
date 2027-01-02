export const SILK_VERTEX = `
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
  // La vague agit surtout sur les côtés : si elle fait reculer le ruban, il se retourne et paraît cassé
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

export const SILK_FRAGMENT = `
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
