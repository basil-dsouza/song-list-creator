import { Component } from 'react'

class ErrorBoundary extends Component {
    constructor(props) {
        super(props)
        this.state = { hasError: false, error: null }
    }

    static getDerivedStateFromError(error) {
        return { hasError: true, error }
    }

    componentDidCatch(error, info) {
        console.error('Unhandled UI error:', error, info)
    }

    render() {
        if (this.state.hasError) {
            return (
                <div className="min-h-screen flex items-center justify-center p-6 text-center">
                    <div className="glass-panel max-w-md w-full space-y-4 border-red-500/30">
                        <h1 className="text-2xl font-heading font-bold text-amber-100">Something went wrong</h1>
                        <p className="text-sm text-gray-400">
                            An unexpected error occurred while rendering this page. Reloading usually resolves it.
                        </p>
                        <div className="flex justify-center gap-3 pt-2">
                            <button
                                type="button"
                                onClick={() => window.location.reload()}
                                className="btn-primary text-sm"
                            >
                                Reload App
                            </button>
                            <button
                                type="button"
                                onClick={() => { window.location.href = '/' }}
                                className="btn-secondary text-sm"
                            >
                                Go Home
                            </button>
                        </div>
                    </div>
                </div>
            )
        }
        return this.props.children
    }
}

export default ErrorBoundary
