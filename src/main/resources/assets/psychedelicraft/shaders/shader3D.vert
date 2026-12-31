#version 120

uniform mat4 psInverseView;
uniform int psSky;

varying vec2 texFractal0Coords;
varying vec2 psBandCoords;
varying vec3 normalVector;
varying vec4 projGLPos;

void main()
{
    gl_Position = ftransform();
    projGLPos = gl_Position;
    vec4 eye = gl_ModelViewMatrix * gl_Vertex;
    vec3 relative = (psInverseView * eye).xyz;
    normalVector = normalize(gl_NormalMatrix * gl_Normal);
    gl_TexCoord[0] = gl_TextureMatrix[0] * gl_MultiTexCoord0;
    gl_TexCoord[1] = gl_TextureMatrix[1] * gl_MultiTexCoord1;
    texFractal0Coords = psFractalUV(relative);
    gl_FrontColor = gl_Color;
    gl_FogFragCoord = length(eye.xyz);
    if (psSky == 0)
        psWarp(gl_Position, relative);
    psBandCoords = psBands(relative, gl_Position.x, gl_Vertex.xyz, gl_FogFragCoord);
}
