class WebSocketService {
  constructor() {
    this.ws = null;
    this.reconnectInterval = 5000;
    this.reconnectAttempts = 0;
    this.reconnectTimer = null;
    this.manualDisconnect = false;
    this.messageHandlers = {};
  }

  connect(userId) {
    if (!userId) return;
    this.userId = userId;
    this.manualDisconnect = false;
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
    if (this.ws && (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING)) {
      return;
    }

    const wsUrl = `ws://localhost:8089/ws`;
    this.ws = new WebSocket(wsUrl);

    this.ws.onopen = () => {
      console.log('WebSocket connected');
      this.reconnectAttempts = 0;
      // 发送登录消息
      this.sendLogin(userId);
    };

    this.ws.onmessage = (event) => {
      try {
        const message = JSON.parse(event.data);
        this.handleMessage(message);
      } catch (error) {
        console.error('Failed to parse WebSocket message:', error);
      }
    };

    this.ws.onclose = () => {
      console.log('WebSocket disconnected');
      this.ws = null;
      this.attemptReconnect();
    };

    this.ws.onerror = (error) => {
      console.error('WebSocket error:', error);
    };
  }

  attemptReconnect() {
    if (this.manualDisconnect || !this.userId) {
      return;
    }

    this.reconnectAttempts++;
    console.log(`Attempting to reconnect... (${this.reconnectAttempts})`);
    this.reconnectTimer = setTimeout(() => {
      this.connect(this.userId);
    }, this.reconnectInterval);
  }

  sendLogin(userId) {
    const loginMessage = {
      type: 1, // LOGIN
      senderId: userId,
      authToken: localStorage.getItem('token'),
      content: 'Login'
    };
    this.send(loginMessage);
  }

  sendLogout(userId) {
    const logoutMessage = {
      type: 2, // LOGOUT
      senderId: userId,
      content: 'Logout'
    };
    this.send(logoutMessage);
  }

  sendChat(receiverId, targetType, content, messageId) {
    const chatMessage = {
      type: 3, // CHAT
      senderId: this.userId,
      receiverId: receiverId,
      targetType: targetType,
      content: content,
      messageId: messageId
    };
    this.send(chatMessage);
  }

  sendReadReceipt(messageId, senderId, receiverId) {
    const readReceiptMessage = {
      type: 7, // READ_RECEIPT
      senderId: receiverId,
      receiverId: senderId,
      messageId: messageId
    };
    this.send(readReceiptMessage);
  }

  sendHeartbeat() {
    const heartbeatMessage = {
      type: 6, // HEARTBEAT
      content: 'ping'
    };
    this.send(heartbeatMessage);
  }

  send(message) {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify(message));
    } else {
      console.error('WebSocket is not connected');
    }
  }

  handleMessage(message) {
    const { type } = message;
    if (this.messageHandlers[type]) {
      this.messageHandlers[type].forEach(handler => handler(message));
    }
  }

  on(type, handler) {
    if (!this.messageHandlers[type]) {
      this.messageHandlers[type] = [];
    }
    this.messageHandlers[type].push(handler);
  }

  off(type, handler) {
    if (this.messageHandlers[type]) {
      this.messageHandlers[type] = this.messageHandlers[type].filter(h => h !== handler);
    }
  }

  disconnect() {
    this.manualDisconnect = true;
    this.reconnectAttempts = 0;
    this.userId = null;
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
    if (this.ws) {
      this.ws.close();
      this.ws = null;
    }
  }
}

// 导出单例
const websocketService = new WebSocketService();
export default websocketService;
