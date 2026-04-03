import React from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { useAuthStore } from './store/authStore';
import Home from './pages/Home';
import Login from './pages/Auth/Login';
import Register from './pages/Auth/Register';
import TranslatePage from './pages/Translate';
import Profile from './pages/Profile';
import './index.css';

function ProtectedRoute({ children }: { children: React.ReactNode }) {
    const isAuthenticated = useAuthStore((s) => s.isAuthenticated());
    return isAuthenticated ? <>{children}</> : <Navigate to="/login" />;
}

ReactDOM.createRoot(document.getElementById('root')!).render(
    <React.StrictMode>
        <BrowserRouter>
            <Routes>
                <Route path="/"         element={<Home />} />
                <Route path="/login"    element={<Login />} />
                <Route path="/register" element={<Register />} />
                <Route path="/translate" element={
                    <ProtectedRoute><TranslatePage /></ProtectedRoute>
                } />
                <Route path="/profile"  element={
                    <ProtectedRoute><Profile /></ProtectedRoute>
                } />
            </Routes>
        </BrowserRouter>
    </React.StrictMode>
);