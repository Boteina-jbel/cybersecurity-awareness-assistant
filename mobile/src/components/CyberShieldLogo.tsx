import React from 'react';
import { View, StyleSheet } from 'react-native';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { LinearGradient } from 'expo-linear-gradient';
import { Colors } from '../theme/colors';

interface Props {
  size?: number;
}

export const CyberShieldLogo: React.FC<Props> = ({ size = 76 }) => {
  const outer = size + 18;
  return (
    <View style={[styles.outerRing, { width: outer, height: outer, borderRadius: outer / 2 }]}>
      <LinearGradient
        colors={['rgba(0, 212, 255, 0.28)', 'rgba(0, 229, 168, 0.12)']}
        start={{ x: 0, y: 0 }}
        end={{ x: 1, y: 1 }}
        style={[styles.innerBadge, { width: size, height: size, borderRadius: size * 0.3 }]}
      >
        <MaterialCommunityIcons name="shield-lock-outline" size={size * 0.56} color={Colors.primary} />
      </LinearGradient>
    </View>
  );
};

const styles = StyleSheet.create({
  outerRing: {
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: 1,
    borderColor: 'rgba(0, 212, 255, 0.3)',
    backgroundColor: 'rgba(0, 212, 255, 0.05)',
  },
  innerBadge: {
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: 1.5,
    borderColor: Colors.primary,
  },
});
