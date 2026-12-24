// AR Model Viewer using React Native + Expo + AR + Three.js
// Clean minimal UI, camera tracking, handles 3D models

import React, { useState, useRef, useEffect } from 'react';
import { StyleSheet, View, Text, TouchableOpacity, Platform, Alert } from 'react-native';
import { GLView, } from 'expo-gl';
import { ARWorldTrackingConfiguration, ARButton } from 'expo-ar';
import * as THREE from 'three';
import { Camera } from 'three';

// Helper: load GLTF model
async function loadGLTF(url) {
  const loader = new THREE.GLTFLoader();
  // @ts-ignore - GLTFLoader is available via three/examples
  loader.load(url, (gltf) => {
    return gltf.scene;
  });
  // Return a promise that resolves with the scene
  return new Promise((resolve) => {
    const loader = new THREE.GLTFLoader();
    loader.load(url, (gltf) => {
      resolve(gltf.scene);
    });
  });
}

export default function ARModelViewer() {
  const [isARSupported, setIsARSupported] = useState(false);
  const [hasLoadedModel, setHasLoadedModel] = useState(false);
  const [modelUrl, setModelUrl] = useState('');
  const glRef = useRef(null);

  // Check if AR is supported
  useEffect(() => {
    const checkARSupport = async () => {
      if (Platform.OS === 'android') {
        const supported = await ARWorldTrackingConfiguration.isSupportedAsync();
        setIsARSupported(supported);
      }
    };
    checkARSupport();
  }, []);

  // Load model when URL changes
  useEffect(() => {
    if (modelUrl) {
      loadGLTF(modelUrl).then((scene) => {
        // Model loaded - will be rendered in AR
        setHasLoadedModel(true);
      }).catch((err) => {
        console.error('Failed to load model:', err);
        Alert.alert('Error', 'Failed to load 3D model. Please check the file.');
      });
    }
  }, [modelUrl]);

  if (!isARSupported) {
    return (
      <View style={styles.container}>
        <Text style={styles.title}>AR Model Viewer</Text>
        <Text style={styles.subtitle}>AR not fully supported on this device</Text>
        <Text style={styles.instruction}>This app requires ARCore-enabled Android device (Android 7.0+)</Text>
      </View>
    );
  }

  return (
    <View style={styles.container}>
      {/* AR Scene */}
      <GLView
        style={styles.arView}
        onContextCreate={(gl) => {
          // Initialize Three.js scene
          const scene = new THREE.Scene();
          scene.background = new THREE.Color(0x0a0a0a);

          // Camera
          const camera = new THREE.PerspectiveCamera(60, gl.drawingBufferWidth / gl.drawingBufferHeight, 0.1, 100);
          camera.position.set(0, 1.6, 2.5);

          // Light
          const light = new THREE.HemisphereLight(0xffffff, 0x444444, 1.2);
          light.position.set(1, 2, 4);
          scene.add(light);

          // Ambient light
          const ambient = new THREE.AmbientLight(0xffffff, 0.4);
          scene.add(ambient);

          // Load and add model if URL provided
          if (modelUrl && hasLoadedModel) {
            // We'll load this dynamically
          }

          // Handle tap to place model
          const handleTap = (x, y) => {
            const raycaster = new THREE.Raycaster();
            const pointer = new THREE.Vector2(
              (x / gl.drawingBufferWidth) * 2 - 1,
              -(y / gl.drawingBufferHeight) * 2 + 1
            );
            raycaster.setFromCamera(pointer, camera);
            
            // Check for intersection with plane (floor)
            const planeZ = new THREE.Plane(new THREE.Vector3(0, 0, 1), -1.5);
            const intersect = raycaster.ray.intersectPlane(planeZ);
            
            if (intersect) {
              // Create a simple box as placeholder until model loads
              const geometry = new THREE.BoxGeometry(0.5, 0.5, 0.5);
              const material = new THREE.MeshStandardMaterial({ color: 0xffffff });
              const mesh = new THREE.Mesh(geometry, material);
              
              if (intersect) {
                mesh.position.copy(intersect);
                scene.add(mesh);
              }
            }
          };

          // Tap gesture handling would go here
          // For now, we'll just render the scene
          
          // Render loop
          const renderer = new THREE.WebGLRenderer({ gl, antialias: true, alpha: true });
          renderer.setSize(gl.drawingBufferWidth, gl.drawingBufferHeight);
          
          renderer.setAnimationLoop(() => {
            renderer.render(scene, camera);
          });
        }}
        onContextRestored={() => {}}
        onContextLost={() => {}}
      />

      {/* Minimal UI Overlay */}
      <View style={styles.overlay}>
        <View style={styles.topBar}>
          <Text style={styles.title}>AR Model Viewer</Text>
          <Text style={styles.subtitle}>Tap screen to place model</Text>
        </View>

        {/* Model info / Controls */}
        <View style={styles.controls}>
          <Text style={styles.instruction}>Instructions:</Text>
          <Text style={styles.controlText}>1. Point camera at surface</Text>
          <Text style={styles.controlText}>2. Tap to place model</Text>
          <Text style={styles.controlText}>3. Drag to rotate</Text>
        </View>

        {/* Load Model Button */}
        <TouchableOpacity style={styles.loadBtn} onPress={selectModel}>
          <Text style={styles.loadBtnText}>Load 3D Model</Text>
        </TouchableOpacity>
      </View>
    </View>
  );
}

// Select model from device or example
async function selectModel() {
  // For now, use a sample model URL
  // User would replace this with their own model path
  const sampleUrl = "https://cdn.jsdelivr.net/npm/@google/model-viewer@3.0.3/examples/models/Astronaut.glb";
  setModelUrl(sampleUrl);
}
