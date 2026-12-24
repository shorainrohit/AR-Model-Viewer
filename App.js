import React, { useMemo, useRef, useState } from 'react';
import {
  SafeAreaView, View, Text, TextInput, Pressable, StyleSheet,
  StatusBar, ActivityIndicator, Alert, Platform
} from 'react-native';
import { WebView } from 'react-native-webview';
import * as DocumentPicker from 'expo-document-picker';
import * as FileSystem from 'expo-file-system';

const VIEWER_HTML = `<!doctype html>
<html>
<head>
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<style>
html,body{margin:0;width:100%;height:100%;overflow:hidden;background:#090b10;color:#fff;font-family:Arial,sans-serif}
model-viewer{width:100%;height:100%;background:#090b10;--poster-color:#090b10}
#hint{position:absolute;left:12px;right:12px;bottom:16px;text-align:center;color:#c7cbd4;font-size:12px;pointer-events:none;text-shadow:0 1px 4px #000}
</style>
<script type="module" src="https://unpkg.com/@google/model-viewer/dist/model-viewer.min.js"></script>
</head>
<body>
<model-viewer id="viewer" camera-controls touch-action="pan-y" shadow-intensity="1"
  exposure="1" environment-image="neutral" ar ar-modes="scene-viewer webxr"
  ar-scale="auto" auto-rotate>
</model-viewer>
<div id="hint">Load a .glb model using the controls above. Use the AR icon to place supported online models.</div>
<script>
window.setModel = function(uri, allowAR) {
  const v=document.getElementById('viewer');
  v.removeAttribute('src');
  v.setAttribute('src',uri);
  if(allowAR){v.setAttribute('ar','');v.setAttribute('ar-modes','scene-viewer webxr');}
  else {v.removeAttribute('ar');}
  v.dismissPoster?.();
};
window.setModelBase64 = function(base64, mimeType) {
  const v=document.getElementById('viewer');
  try {
    const binary=atob(base64);
    const bytes=new Uint8Array(binary.length);
    for(let i=0;i<binary.length;i++) bytes[i]=binary.charCodeAt(i);
    const blob=new Blob([bytes],{type:mimeType || 'model/gltf-binary'});
    const objectUrl=URL.createObjectURL(blob);
    const previous=v.dataset.objectUrl;
    v.dataset.objectUrl=objectUrl;
    v.removeAttribute('ar');
    v.setAttribute('src',objectUrl);
    if(previous) URL.revokeObjectURL(previous);
  } catch(err) {
    document.getElementById('hint').textContent='Could not decode local model: '+err.message;
  }
};
v.addEventListener('load',()=>{document.getElementById('hint').textContent='Model ready • Drag to orbit • Pinch to zoom';});
v.addEventListener('error',()=>{document.getElementById('hint').textContent='Model failed to load. Try another GLB file.';});
window.addEventListener('error',e=>{document.getElementById('hint').textContent='Could not load model. Check the URL or file.';});
</script>
</body></html>`;

export default function App() {
  const web = useRef(null);
  const [url, setUrl] = useState('');
  const [loading, setLoading] = useState(false);
  const [modelName, setModelName] = useState('No model loaded');

  const injectModel = (uri, allowAR) => {
    const payload = JSON.stringify(uri);
    web.current?.injectJavaScript(`window.setModel(${payload}, ${allowAR ? 'true' : 'false'}); true;`);
  };

  const loadUrl = () => {
    const trimmed = url.trim();
    const cleanUrl = trimmed.split('?')[0].toLowerCase();
    const isHttp = trimmed.startsWith('https://') || trimmed.startsWith('http://');
    if (!isHttp || !(cleanUrl.endsWith('.glb') || cleanUrl.endsWith('.gltf'))) {
      Alert.alert('Invalid model URL', 'Enter a direct HTTPS/HTTP link ending in .glb or .gltf.');
      return;
    }
    setLoading(true);
    setModelName(trimmed.split('/').pop().split('?')[0] || 'Online model');
    injectModel(trimmed, true);
    setTimeout(() => setLoading(false), 1200);
  };

  const pickFile = async () => {
    try {
      const result = await DocumentPicker.getDocumentAsync({
        type: ['model/gltf-binary', 'model/gltf+json', 'application/octet-stream'],
        copyToCacheDirectory: true,
        multiple: false
      });
      if (result.canceled || !result.assets?.length) return;
      const file = result.assets[0];
      const lowerName = file.name.toLowerCase();
      if (!(lowerName.endsWith('.glb') || lowerName.endsWith('.gltf'))) {
        Alert.alert('Unsupported file', 'Choose a .glb or .gltf file.');
        return;
      }
      if (lowerName.endsWith('.gltf')) {
        Alert.alert('GLTF limitation', 'For local files, use a self-contained .glb. A .gltf may depend on separate texture and buffer files.');
        return;
      }
      setModelName(file.name);
      setLoading(true);
      const base64 = await FileSystem.readAsStringAsync(file.uri, { encoding: FileSystem.EncodingType.Base64 });
      const payload = JSON.stringify(base64);
      web.current?.injectJavaScript(`window.setModelBase64(${payload}, 'model/gltf-binary'); true;`);
      setTimeout(() => setLoading(false), 2500);
      Alert.alert('Loading model', 'The local GLB is being loaded into the 3D viewer. Local-file AR placement is not supported; use a hosted HTTPS model URL for AR.');
    } catch (e) {
      Alert.alert('File error', String(e));
    }
  };

  return (
    <SafeAreaView style={styles.root}>
      <StatusBar barStyle="light-content" backgroundColor="#090b10" />
      <View style={styles.header}>
        <View style={styles.brandRow}>
          <View style={styles.mark}><Text style={styles.markText}>AR</Text></View>
          <View style={{flex:1}}>
            <Text style={styles.title}>AR MODEL VIEWER</Text>
            <Text style={styles.subtitle}>GLB / GLTF • REAL-WORLD AR</Text>
          </View>
        </View>
        <Text style={styles.fileName} numberOfLines={1}>{modelName}</Text>
        <View style={styles.urlRow}>
          <TextInput
            value={url}
            onChangeText={setUrl}
            placeholder="Paste direct .glb / .gltf URL"
            placeholderTextColor="#747b89"
            autoCapitalize="none"
            autoCorrect={false}
            keyboardType="url"
            style={styles.input}
            returnKeyType="go"
            onSubmitEditing={loadUrl}
          />
          <Pressable style={styles.loadButton} onPress={loadUrl}>
            <Text style={styles.loadText}>LOAD</Text>
          </Pressable>
        </View>
        <View style={styles.actionRow}>
          <Pressable style={styles.fileButton} onPress={pickFile}>
            <Text style={styles.fileButtonText}>＋  Choose model from device</Text>
          </Pressable>
        </View>
      </View>
      <View style={styles.viewer}>
        <WebView
          ref={web}
          source={{html: VIEWER_HTML, baseUrl: 'https://localhost'}}
          originWhitelist={['*']}
          javaScriptEnabled
          domStorageEnabled
          allowFileAccess
          allowFileAccessFromFileURLs
          allowUniversalAccessFromFileURLs
          mixedContentMode="always"
          setSupportMultipleWindows={false}
          onLoadEnd={() => setLoading(false)}
          onError={() => {setLoading(false); Alert.alert('Viewer error', 'The 3D viewer could not be initialized.');}}
          style={styles.web}
        />
        {loading && <View style={styles.loading}><ActivityIndicator size="large" color="#ff7900" /></View>}
      </View>
      <View style={styles.footer}>
        <Text style={styles.footerText}>Drag to orbit  •  Pinch to zoom  •  AR works with compatible ARCore devices</Text>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  root:{flex:1,backgroundColor:'#090b10'},
  header:{paddingHorizontal:16,paddingTop:12,paddingBottom:12,backgroundColor:'#11151d',borderBottomWidth:1,borderBottomColor:'#252b36'},
  brandRow:{flexDirection:'row',alignItems:'center',gap:12},
  mark:{width:42,height:42,borderRadius:12,backgroundColor:'#ff7900',alignItems:'center',justifyContent:'center'},
  markText:{fontSize:17,fontWeight:'900',color:'#111'},
  title:{color:'#fff',fontSize:15,fontWeight:'900',letterSpacing:1.2},
  subtitle:{color:'#8992a1',fontSize:10,letterSpacing:1.1,marginTop:3},
  fileName:{color:'#b9c0cb',fontSize:11,marginTop:12,marginBottom:8},
  urlRow:{flexDirection:'row',gap:8},
  input:{flex:1,minWidth:0,height:46,borderRadius:10,backgroundColor:'#090d14',borderWidth:1,borderColor:'#303846',paddingHorizontal:12,color:'#fff',fontSize:13},
  loadButton:{height:46,paddingHorizontal:17,borderRadius:10,backgroundColor:'#ff7900',alignItems:'center',justifyContent:'center'},
  loadText:{color:'#111',fontSize:12,fontWeight:'900',letterSpacing:0.8},
  actionRow:{marginTop:9},
  fileButton:{height:40,borderRadius:9,borderWidth:1,borderColor:'#3a424f',alignItems:'center',justifyContent:'center'},
  fileButtonText:{color:'#e3e7ee',fontSize:12,fontWeight:'700'},
  viewer:{flex:1,overflow:'hidden'},
  web:{flex:1,backgroundColor:'#090b10'},
  loading:{position:'absolute',top:0,left:0,right:0,bottom:0,backgroundColor:'#090b1077',alignItems:'center',justifyContent:'center'},
  footer:{paddingHorizontal:10,paddingVertical:10,borderTopWidth:1,borderTopColor:'#252b36',backgroundColor:'#11151d'},
  footerText:{textAlign:'center',fontSize:10,color:'#929baa'}
});
