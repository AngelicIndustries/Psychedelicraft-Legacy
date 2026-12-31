#version 120

varying vec3 projected;
varying float opacity;
varying float distanceToEye;

void main()
{
    vec4 eye = gl_ModelViewMatrix * gl_Vertex;
    gl_Position = gl_ProjectionMatrix * eye;
    projected = vec3((gl_Position.xy + gl_Position.ww) * 0.5, gl_Position.w);
    opacity = gl_Color.a;
    distanceToEye = length(eye.xyz);
}
