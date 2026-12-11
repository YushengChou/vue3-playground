import { Capacitor, registerPlugin } from '@capacitor/core'

export interface MockLocationOptions {
  latitude: number
  longitude: number
  altitude?: number
  accuracy?: number
  speed?: number
  bearing?: number
}

interface MockLocationPlugin {
  setLocation(options: MockLocationOptions): Promise<void>
  stop(): Promise<void>
  startFloatingController(options: MockLocationOptions): Promise<{ started?: boolean; needsOverlayPermission?: boolean }>
  stopFloatingController(): Promise<void>
  getStatus(): Promise<{ available: boolean; isSelectedMockApp: boolean; message: string }>
}

const NativeMockLocation = registerPlugin<MockLocationPlugin>('MockLocation')

export const mockLocation = {
  isAvailable: () => Capacitor.isNativePlatform() && Capacitor.getPlatform() === 'android',
  setLocation: (options: MockLocationOptions) => NativeMockLocation.setLocation(options),
  stop: () => NativeMockLocation.stop(),
  getStatus: () => NativeMockLocation.getStatus(),
  startFloatingController: (options: MockLocationOptions) => NativeMockLocation.startFloatingController(options),
  stopFloatingController: () => NativeMockLocation.stopFloatingController(),
}
