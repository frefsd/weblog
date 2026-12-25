<script setup>
/**
 * 轨道观测站 3D 粒子星云画布。
 *
 * 职责：只在浏览器可见且允许动效时按需加载 three，渲染粒子星云/邻近连线/光晕，
 * 并在组件卸载、离屏或标签页隐藏时彻底释放与暂停。Hero 文案由父组件以普通 DOM 提供，
 * 本组件仅作背景层，保证 SEO 预渲染与 prefers-reduced-motion 不受影响。
 */
import { onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue'
import { useDocumentVisibility, useIntersectionObserver } from '@vueuse/core'

const host = ref(null)
const reducedMotion = shallowRef(false)
const webglReady = shallowRef(false)
const visibility = useDocumentVisibility()

let disposed = false
let started = false
let rafId = 0
let resizeObserver = null
let intersectionStop = null
let visibilityStop = null
let startLoop = null
let cleanupScene = null
let isIntersecting = true
let motionMedia = null

function isMobileViewport() {
    return window.matchMedia('(max-width: 760px)').matches || window.innerWidth < 760
}

function webglSupported() {
    try {
        const canvas = document.createElement('canvas')
        return Boolean(
            window.WebGLRenderingContext &&
            (canvas.getContext('webgl2') || canvas.getContext('webgl'))
        )
    } catch {
        return false
    }
}

function shouldRun() {
    return !disposed && started && !reducedMotion.value && webglReady.value &&
        isIntersecting && visibility.value === 'visible'
}

function stopFrame() {
    if (rafId) {
        window.cancelAnimationFrame(rafId)
        rafId = 0
    }
}

function syncPlayback() {
    if (disposed) return
    if (!shouldRun()) {
        stopFrame()
    } else if (started && cleanupScene) {
        startLoop?.()
    } else {
        initScene()
    }
}

async function initScene() {
    if (started || disposed || !host.value) return
    if (reducedMotion.value || !webglSupported()) return
    started = true

    // 动态 import：首屏 HTML/主包不含 Three.js，预渲染与低端设备零负担
    const THREE = await import('three')
    if (disposed || !host.value) {
        started = false
        return
    }

    const mobile = isMobileViewport()
    const count = mobile ? 320 : 1180
    const maxDpr = mobile ? 1.5 : 1.75
    const linkDistance = mobile ? 0 : 2.7
    const maxLinks = mobile ? 0 : 420
    const frameInterval = mobile ? 1000 / 30 : 0

    let renderer
    try {
        renderer = new THREE.WebGLRenderer({
            alpha: true,
            antialias: !mobile,
            powerPreference: 'low-power',
        })
    } catch {
        started = false
        return
    }

    renderer.setClearColor(0x000000, 0)
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, maxDpr))
    renderer.domElement.className = 'cosmic-canvas'
    renderer.domElement.setAttribute('aria-hidden', 'true')
    host.value.appendChild(renderer.domElement)
    webglReady.value = true

    const scene = new THREE.Scene()
    scene.fog = new THREE.FogExp2(0x060b14, 0.032)
    const camera = new THREE.PerspectiveCamera(56, 1, 0.1, 120)
    camera.position.set(0, 0, 21)

    const nebulaGroup = new THREE.Group()
    scene.add(nebulaGroup)

    // 粒子位置：三旋臂星云 + 纵深散布，向右侧偏移为左侧文案留出呼吸空间
    const positions = new Float32Array(count * 3)
    const colors = new Float32Array(count * 3)
    const basePositions = new Float32Array(count * 3)
    const palette = [
        new THREE.Color(0x38e1ff), // 青蓝主光
        new THREE.Color(0x4f7cff), // 电光蓝
        new THREE.Color(0x9b6bff), // 星云紫点缀
        new THREE.Color(0x5ff2c8), // 薄荷青极少量点缀
    ]
    const weights = [0.42, 0.36, 0.17, 0.05]

    function pickColor() {
        const r = Math.random()
        let acc = 0
        for (let i = 0; i < weights.length; i++) {
            acc += weights[i]
            if (r <= acc) return palette[i]
        }
        return palette[1]
    }

    for (let i = 0; i < count; i++) {
        const arm = i % 3
        const radius = 1.4 + Math.pow(Math.random(), 0.72) * 12.5
        const angle = arm * ((Math.PI * 2) / 3) + radius * 0.29 + (Math.random() - 0.5) * 0.95
        const x = Math.cos(angle) * radius * 1.45 + 3.4
        const y = Math.sin(angle) * radius * 0.66 + (Math.random() - 0.5) * 2.6
        const z = (Math.random() - 0.5) * (mobile ? 9 : 13)
        const idx = i * 3
        basePositions[idx] = x
        basePositions[idx + 1] = y
        basePositions[idx + 2] = z
        positions[idx] = x
        positions[idx + 1] = y
        positions[idx + 2] = z

        const color = pickColor()
        const brightness = 0.72 + Math.random() * 0.28
        colors[idx] = color.r * brightness
        colors[idx + 1] = color.g * brightness
        colors[idx + 2] = color.b * brightness
    }

    const particleGeometry = new THREE.BufferGeometry()
    const particleAttribute = new THREE.BufferAttribute(positions, 3)
    particleAttribute.setUsage(THREE.DynamicDrawUsage)
    particleGeometry.setAttribute('position', particleAttribute)
    particleGeometry.setAttribute('color', new THREE.BufferAttribute(colors, 3))

    // 程序化圆形柔光点，不请求外部纹理，避免预渲染网络依赖
    const spriteCanvas = document.createElement('canvas')
    spriteCanvas.width = 64
    spriteCanvas.height = 64
    const ctx = spriteCanvas.getContext('2d')
    const gradient = ctx.createRadialGradient(32, 32, 0, 32, 32, 32)
    gradient.addColorStop(0, 'rgba(255,255,255,1)')
    gradient.addColorStop(0.26, 'rgba(255,255,255,0.72)')
    gradient.addColorStop(0.62, 'rgba(255,255,255,0.18)')
    gradient.addColorStop(1, 'rgba(255,255,255,0)')
    ctx.fillStyle = gradient
    ctx.fillRect(0, 0, 64, 64)
    const pointTexture = new THREE.CanvasTexture(spriteCanvas)

    const particleMaterial = new THREE.PointsMaterial({
        size: mobile ? 0.24 : 0.28,
        map: pointTexture,
        vertexColors: true,
        transparent: true,
        opacity: 0.9,
        depthWrite: false,
        blending: THREE.AdditiveBlending,
        sizeAttenuation: true,
    })
    nebulaGroup.add(new THREE.Points(particleGeometry, particleMaterial))

    // 空间纵深蓝青紫光晕（WebGL 层，与 CSS fallback 呼应）
    const glows = [
        { color: 0x38e1ff, x: 8, y: 4, z: -12, size: 22, opacity: 0.18 },
        { color: 0x4f7cff, x: -6, y: -3, z: -16, size: 26, opacity: 0.16 },
        { color: 0x9b6bff, x: 4, y: -5, z: -18, size: 20, opacity: 0.13 },
    ].map(({ color, x, y, z, size, opacity }) => {
        const material = new THREE.SpriteMaterial({
            map: pointTexture,
            color,
            transparent: true,
            opacity,
            depthWrite: false,
            blending: THREE.AdditiveBlending,
        })
        const sprite = new THREE.Sprite(material)
        sprite.position.set(x, y, z)
        sprite.scale.set(size, size, 1)
        nebulaGroup.add(sprite)
        return material
    })

    // 细轨道环：强化「轨道观测站」的空间参照
    const orbitGeometry = new THREE.RingGeometry(7.4, 7.43, 96)
    const orbitMaterial = new THREE.MeshBasicMaterial({
        color: 0x38e1ff,
        transparent: true,
        opacity: 0.12,
        side: THREE.DoubleSide,
        depthWrite: false,
    })
    const orbit = new THREE.Mesh(orbitGeometry, orbitMaterial)
    orbit.rotation.x = Math.PI * 0.36
    orbit.rotation.y = -0.28
    orbit.position.set(3.4, 0, -5)
    nebulaGroup.add(orbit)

    // 邻近粒子动态连接线（PC 限制数量，手机关闭）
    const linePositions = linkDistance > 0 ? new Float32Array(maxLinks * 6) : null
    const lineColors = linkDistance > 0 ? new Float32Array(maxLinks * 6) : null
    let lineGeometry = null
    let lineMaterial = null
    if (linePositions) {
        lineGeometry = new THREE.BufferGeometry()
        const linePosAttr = new THREE.BufferAttribute(linePositions, 3)
        const lineColorAttr = new THREE.BufferAttribute(lineColors, 3)
        linePosAttr.setUsage(THREE.DynamicDrawUsage)
        lineColorAttr.setUsage(THREE.DynamicDrawUsage)
        lineGeometry.setAttribute('position', linePosAttr)
        lineGeometry.setAttribute('color', lineColorAttr)
        lineMaterial = new THREE.LineBasicMaterial({
            vertexColors: true,
            transparent: true,
            opacity: 0.28,
            depthWrite: false,
            blending: THREE.AdditiveBlending,
        })
        nebulaGroup.add(new THREE.LineSegments(lineGeometry, lineMaterial))
    }

    const pointer = { x: 0, y: 0, tx: 0, ty: 0 }

    function onPointerMove(event) {
        const rect = host.value?.getBoundingClientRect()
        if (!rect || !rect.width || !rect.height) return
        pointer.tx = ((event.clientX - rect.left) / rect.width - 0.5) * 2
        pointer.ty = ((event.clientY - rect.top) / rect.height - 0.5) * 2
    }

    function onPointerLeave() {
        pointer.tx = 0
        pointer.ty = 0
    }

    if (!mobile) {
        window.addEventListener('pointermove', onPointerMove, { passive: true })
        document.addEventListener('pointerleave', onPointerLeave, { passive: true })
    }

    function resize() {
        if (!host.value || disposed) return
        const width = Math.max(1, host.value.clientWidth)
        const height = Math.max(1, host.value.clientHeight)
        renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, maxDpr))
        renderer.setSize(width, height, false)
        camera.aspect = width / height
        camera.updateProjectionMatrix()
    }

    resize()
    if (typeof ResizeObserver !== 'undefined') {
        resizeObserver = new ResizeObserver(resize)
        resizeObserver.observe(host.value)
    }

    const clock = new THREE.Clock()
    let elapsed = 0
    let lastFrame = 0
    const maxLinkDistanceSq = linkDistance * linkDistance

    function updateLinks(breath) {
        if (!linePositions) return
        let segments = 0
        const stride = 3
        for (let i = 0; i < count && segments < maxLinks; i += stride) {
            const ix = i * 3
            for (let j = i + stride; j < count && segments < maxLinks; j += stride) {
                const jx = j * 3
                const dx = positions[ix] - positions[jx]
                const dy = positions[ix + 1] - positions[jx + 1]
                const dz = positions[ix + 2] - positions[jx + 2]
                const dSq = dx * dx + dy * dy + dz * dz
                if (dSq > maxLinkDistanceSq) continue
                const fade = (1 - Math.sqrt(dSq) / linkDistance) * 0.5 * breath
                const offset = segments * 6
                linePositions[offset] = positions[ix]
                linePositions[offset + 1] = positions[ix + 1]
                linePositions[offset + 2] = positions[ix + 2]
                linePositions[offset + 3] = positions[jx]
                linePositions[offset + 4] = positions[jx + 1]
                linePositions[offset + 5] = positions[jx + 2]
                for (let k = 0; k < 3; k++) {
                    lineColors[offset + k] = colors[ix + k] * fade
                    lineColors[offset + 3 + k] = colors[jx + k] * fade
                }
                segments++
            }
        }
        lineGeometry.setDrawRange(0, segments * 2)
        lineGeometry.attributes.position.needsUpdate = true
        lineGeometry.attributes.color.needsUpdate = true
    }

    function renderFrame(now) {
        stopFrame()
        if (!shouldRun()) return
        if (frameInterval && now - lastFrame < frameInterval) {
            rafId = window.requestAnimationFrame(renderFrame)
            return
        }
        lastFrame = now

        const delta = Math.min(clock.getDelta(), 0.05)
        elapsed += delta
        const breath = 1 + Math.sin(elapsed * 0.55) * 0.035

        pointer.x += (pointer.tx - pointer.x) * 0.045
        pointer.y += (pointer.ty - pointer.y) * 0.045
        nebulaGroup.rotation.y = elapsed * 0.055 + pointer.x * 0.16
        nebulaGroup.rotation.x = pointer.y * 0.1
        orbit.rotation.z = elapsed * 0.08

        // 呼吸聚合/扩散：基于基准位置缓慢缩放，不累积漂移
        for (let i = 0; i < count; i++) {
            const idx = i * 3
            positions[idx] = basePositions[idx] * breath
            positions[idx + 1] = basePositions[idx + 1] * breath
            positions[idx + 2] = basePositions[idx + 2] * breath
        }
        particleAttribute.needsUpdate = true
        updateLinks(breath)
        renderer.render(scene, camera)
        rafId = window.requestAnimationFrame(renderFrame)
    }

    startLoop = () => {
        stopFrame()
        clock.getDelta()
        lastFrame = 0
        rafId = window.requestAnimationFrame(renderFrame)
    }

    cleanupScene = () => {
        stopFrame()
        window.removeEventListener('pointermove', onPointerMove)
        document.removeEventListener('pointerleave', onPointerLeave)
        resizeObserver?.disconnect()
        resizeObserver = null
        particleGeometry.dispose()
        particleMaterial.dispose()
        pointTexture.dispose()
        glows.forEach(material => material.dispose())
        orbitGeometry.dispose()
        orbitMaterial.dispose()
        lineGeometry?.dispose()
        lineMaterial?.dispose()
        renderer.dispose()
        renderer.forceContextLoss?.()
        renderer.domElement.remove()
        cleanupScene = null
        startLoop = null
        started = false
        webglReady.value = false
    }

    if (shouldRun()) startLoop()
}

function onMotionChange(event) {
    reducedMotion.value = event.matches
    if (event.matches) {
        stopFrame()
        cleanupScene?.()
    } else {
        syncPlayback()
    }
}

onMounted(() => {
    motionMedia = window.matchMedia('(prefers-reduced-motion: reduce)')
    reducedMotion.value = motionMedia.matches
    motionMedia.addEventListener?.('change', onMotionChange)
    visibilityStop = watch(visibility, syncPlayback)

    const { stop } = useIntersectionObserver(host, ([entry]) => {
        isIntersecting = Boolean(entry?.isIntersecting)
        syncPlayback()
    }, { threshold: 0 })
    intersectionStop = stop

    if (!reducedMotion.value) initScene()
})

onBeforeUnmount(() => {
    disposed = true
    stopFrame()
    motionMedia?.removeEventListener?.('change', onMotionChange)
    intersectionStop?.()
    intersectionStop = null
    visibilityStop?.()
    visibilityStop = null
    cleanupScene?.()
})
</script>

<template>
    <div ref="host" class="cosmic-hero-canvas" :class="{ 'is-fallback': reducedMotion || !webglReady }" aria-hidden="true">
        <div class="cosmic-fallback"></div>
    </div>
</template>

<style scoped>
.cosmic-hero-canvas {
    position: absolute;
    inset: 0;
    overflow: hidden;
    pointer-events: none;
}

.cosmic-hero-canvas :deep(.cosmic-canvas) {
    position: absolute;
    inset: 0;
    display: block;
    width: 100%;
    height: 100%;
    opacity: 0;
    transition: opacity 600ms ease;
}

.cosmic-hero-canvas:not(.is-fallback) :deep(.cosmic-canvas) { opacity: 1; }

/* prefers-reduced-motion / WebGL 不可用时的高质量 CSS 星云渐变降级 */
.cosmic-fallback {
    position: absolute;
    inset: 0;
    background:
        radial-gradient(ellipse 40% 60% at 76% 32%, rgba(56, 225, 255, 0.24), transparent 68%),
        radial-gradient(ellipse 44% 54% at 60% 74%, rgba(79, 124, 255, 0.26), transparent 70%),
        radial-gradient(ellipse 32% 46% at 88% 66%, rgba(155, 107, 255, 0.18), transparent 72%),
        radial-gradient(circle at 70% 46%, rgba(95, 242, 200, 0.08), transparent 36%),
        radial-gradient(ellipse 70% 60% at 74% 48%, rgba(6, 11, 20, 0.05), rgba(6, 11, 20, 0.55) 88%),
        linear-gradient(135deg, #060b14 0%, #0a1120 52%, #0e1a2e 100%);
}

.cosmic-hero-canvas:not(.is-fallback) .cosmic-fallback { opacity: 0; }

.cosmic-fallback::after {
    content: "";
    position: absolute;
    width: 120%;
    aspect-ratio: 1;
    left: 30%;
    top: -48%;
    border: 1px solid rgba(56, 225, 255, 0.16);
    border-radius: 50%;
    box-shadow: 0 0 0 110px rgba(79, 124, 255, 0.05);
}

@media (prefers-reduced-motion: reduce) {
    .cosmic-hero-canvas :deep(.cosmic-canvas) { transition: none; }
}
</style>
