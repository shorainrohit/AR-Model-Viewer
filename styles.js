/* Clean minimal UI styles for AR Model Viewer */
import { StyleSheet } from 'react-native';

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#000',
  },
  arView: {
    position: 'absolute',
    top: 0,
    left: 0,
    right: 0,
    bottom: 0,
  },
  overlay: {
    position: 'absolute',
    top: 0,
    left: 0,
    right: 0,
    bottom: 0,
    pointerEvents: 'none', // Let taps go through to AR view
  },
  topBar: {
    position: 'absolute',
    top: 20,
    left: 20,
    right: 20,
    pointerEvents: 'auto',
  },
  title: {
    color: '#fff',
    fontSize: 24,
    fontWeight: 'bold',
    textAlign: 'center',
  },
  subtitle: {
    color: '#888',
    fontSize: 14,
    marginTop: 4,
    textAlign: 'center',
  },
  controls: {
    position: 'absolute',
    bottom: 120,
    left: 20,
    right: 20,
    pointerEvents: 'auto',
  },
  instruction: {
    color: '#fff',
    fontSize: 13,
    marginBottom: 4,
  },
  controlText: {
    color: '#aaa',
    fontSize: 12,
  },
  loadBtn: {
    position: 'absolute',
    bottom: 40,
    left: 0,
    right: 0,
    backgroundColor: '#fff',
    padding: 16,
    borderRadius: 8,
    alignItems: 'center',
    pointerEvents: 'auto',
  },
  loadBtnText: {
    color: '#000',
    fontSize: 16,
    fontWeight: '600',
  },
});

export default styles;