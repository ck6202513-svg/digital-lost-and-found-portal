/**
 * Three.js Interactive 3D Hero Scene
 * Renders floating geometric 3D campus item nodes + particle field with mouse parallax.
 */
(function () {
    const canvas = document.getElementById('heroThreeCanvas');
    if (!canvas || typeof THREE === 'undefined') {
        return;
    }

    let renderer;
    try {
        renderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: true });
    } catch (e) {
        return; // Graceful fallback if WebGL is disabled
    }

    const scene = new THREE.Scene();
    const camera = new THREE.PerspectiveCamera(55, canvas.clientWidth / Math.max(1, canvas.clientHeight), 0.1, 100);
    camera.position.z = 16;

    const resize = () => {
        const parent = canvas.parentElement;
        const w = parent ? parent.clientWidth : window.innerWidth;
        const h = parent ? parent.clientHeight : 600;
        camera.aspect = w / Math.max(1, h);
        camera.updateProjectionMatrix();
        renderer.setSize(w, h, false);
        renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    };
    resize();
    window.addEventListener('resize', resize);

    // Ambient & Point Lights
    scene.add(new THREE.AmbientLight(0x88ccff, 0.7));
    const cyanLight = new THREE.PointLight(0x22d3ee, 2.2, 40);
    cyanLight.position.set(8, 6, 10);
    scene.add(cyanLight);

    const purpleLight = new THREE.PointLight(0xa855f7, 2.0, 40);
    purpleLight.position.set(-8, -5, 10);
    scene.add(purpleLight);

    // Starfield Particles
    const particleCount = 160;
    const positions = new Float32Array(particleCount * 3);
    for (let i = 0; i < particleCount; i++) {
        positions[i * 3] = (Math.random() - 0.5) * 34;
        positions[i * 3 + 1] = (Math.random() - 0.5) * 20;
        positions[i * 3 + 2] = (Math.random() - 0.5) * 14 - 3;
    }
    const particleGeo = new THREE.BufferGeometry();
    particleGeo.setAttribute('position', new THREE.BufferAttribute(positions, 3));
    const particleMat = new THREE.PointsMaterial({
        color: 0x38bdf8,
        size: 0.11,
        transparent: true,
        opacity: 0.72
    });
    const particles = new THREE.Points(particleGeo, particleMat);
    scene.add(particles);

    // Stylized Floating 3D Objects representing campus items
    const group = new THREE.Group();
    scene.add(group);

    const makeGlassMat = (color) => new THREE.MeshPhysicalMaterial({
        color,
        roughness: 0.2,
        metalness: 0.15,
        transparent: true,
        opacity: 0.72,
        wireframe: false
    });

    const wireMat = new THREE.MeshBasicMaterial({
        color: 0x22d3ee,
        wireframe: true,
        transparent: true,
        opacity: 0.28
    });

    const floaters = [];
    const specs = [
        { geo: new THREE.BoxGeometry(1.1, 2.0, 0.18), color: 0x3b82f6, pos: [4.2, 2.6, 0] },     // Mobile Phone
        { geo: new THREE.BoxGeometry(1.7, 1.1, 0.12), color: 0x06b6d4, pos: [6.8, -1.8, -1] },   // ID Card
        { geo: new THREE.BoxGeometry(1.4, 1.8, 0.42), color: 0x8b5cf6, pos: [2.2, -3.1, 1] },    // Book
        { geo: new THREE.TorusGeometry(0.75, 0.18, 14, 32), color: 0x22d3ee, pos: [-5.5, 3.2, -2] }, // Key Ring
        { geo: new THREE.OctahedronGeometry(0.95, 0), color: 0xa855f7, pos: [7.6, 2.4, -2] },    // Smart Node
        { geo: new THREE.BoxGeometry(1.5, 1.1, 0.55), color: 0x2563eb, pos: [-6.4, -2.6, -1] }   // Wallet / Bag
    ];

    specs.forEach((s, idx) => {
        const mesh = new THREE.Mesh(s.geo, makeGlassMat(s.color));
        const wire = new THREE.Mesh(s.geo, wireMat);
        wire.scale.setScalar(1.06);
        mesh.add(wire);
        mesh.position.set(s.pos[0], s.pos[1], s.pos[2]);
        mesh.userData = {
            baseY: s.pos[1],
            speed: 0.6 + idx * 0.14,
            offset: idx * 1.1
        };
        group.add(mesh);
        floaters.push(mesh);
    });

    let targetX = 0;
    let targetY = 0;
    window.addEventListener('mousemove', (e) => {
        targetX = (e.clientX / window.innerWidth - 0.5) * 1.4;
        targetY = (e.clientY / window.innerHeight - 0.5) * 0.9;
    });

    const clock = new THREE.Clock();
    function animate() {
        requestAnimationFrame(animate);
        const t = clock.getElapsedTime();

        particles.rotation.y = t * 0.03;
        group.rotation.y += (targetX * 0.25 - group.rotation.y) * 0.04;
        group.rotation.x += (-targetY * 0.2 - group.rotation.x) * 0.04;

        floaters.forEach((m) => {
            m.position.y = m.userData.baseY + Math.sin(t * m.userData.speed + m.userData.offset) * 0.45;
            m.rotation.x += 0.004;
            m.rotation.y += 0.006;
        });

        renderer.render(scene, camera);
    }
    animate();
})();
