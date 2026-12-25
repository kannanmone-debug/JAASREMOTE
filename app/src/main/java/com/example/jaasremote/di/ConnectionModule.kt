package com.example.jaasremote.di

import com.example.jaasremote.data.protocol.androidtv.AndroidTvRemoteConnection
import com.example.jaasremote.data.protocol.milink.MiLinkConnection
import com.example.jaasremote.domain.connection.TvConnection
import com.example.jaasremote.domain.diagnostics.AndroidRemoteLogger
import com.example.jaasremote.domain.diagnostics.RemoteLogger
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ConnectionModule {

    @Binds
    @Singleton
    abstract fun bindRemoteLogger(impl: AndroidRemoteLogger): RemoteLogger

    @Binds
    @Singleton
    @Named("milink")
    abstract fun bindMiLinkConnection(impl: MiLinkConnection): TvConnection

    @Binds
    @Singleton
    @Named("atvv2")
    abstract fun bindAndroidTvRemoteConnection(impl: AndroidTvRemoteConnection): TvConnection
}
