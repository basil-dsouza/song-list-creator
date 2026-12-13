import { useEffect, useRef, useState } from 'react'

function GoogleSignInButton({ clientId, onCredential, onError }) {
    const buttonRef = useRef(null)
    const onCredentialRef = useRef(onCredential)
    const onErrorRef = useRef(onError)
    const [scriptReady, setScriptReady] = useState(Boolean(window.google?.accounts?.id))

    useEffect(() => {
        onCredentialRef.current = onCredential
        onErrorRef.current = onError
    }, [onCredential, onError])

    useEffect(() => {
        if (window.google?.accounts?.id) {
            return
        }
        let cancelled = false
        let attempts = 0
        const timer = setInterval(() => {
            attempts += 1
            if (window.google?.accounts?.id) {
                if (!cancelled) setScriptReady(true)
                clearInterval(timer)
            } else if (attempts >= 40) {
                clearInterval(timer)
            }
        }, 150)
        return () => {
            cancelled = true
            clearInterval(timer)
        }
    }, [])

    useEffect(() => {
        if (!clientId || !scriptReady || !buttonRef.current || !window.google?.accounts?.id) {
            return
        }
        try {
            window.google.accounts.id.initialize({
                client_id: clientId,
                callback: (response) => {
                    if (response?.credential) {
                        onCredentialRef.current?.(response.credential)
                    } else {
                        onErrorRef.current?.('Google Sign-In did not return a credential.')
                    }
                }
            })
            buttonRef.current.innerHTML = ''
            window.google.accounts.id.renderButton(buttonRef.current, {
                theme: 'filled_black',
                size: 'large',
                text: 'signin_with',
                shape: 'pill',
                width: 260
            })
        } catch (err) {
            console.error('Failed to render Google Sign-In button:', err)
            onErrorRef.current?.('Unable to initialize Google Sign-In.')
        }
    }, [clientId, scriptReady])

    if (!clientId) {
        return (
            <p className="text-xs text-gray-400">
                Google Sign-In is not configured on this server.
            </p>
        )
    }

    if (!scriptReady) {
        return (
            <div className="text-xs text-amber-200/70 py-2">
                Loading Google Sign-In...
            </div>
        )
    }

    return <div ref={buttonRef} className="flex justify-center" />
}

export default GoogleSignInButton
