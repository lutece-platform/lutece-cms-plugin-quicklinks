/*
 * Copyright (c) 2002-2026, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.quicklinks.business;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.security.SecureRandom;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.quicklinks.service.QuicklinksPlugin;
import fr.paris.lutece.portal.service.plugin.Plugin;
import fr.paris.lutece.portal.service.plugin.PluginService;
import fr.paris.lutece.test.LuteceTestCase;

/**
 * Orders of the entries of a quicklinks: the entries are numbered per parent, a root entry only moves the other root entries;
 * removing an entry removes its sub-entries.
 */
public class EntryHomeOrderTest extends LuteceTestCase
{
    // internal link entries: the HSQL test database has no quicklinks_entry_text table
    private static final int ENTRY_TYPE_INTERNAL_LINK = 4;

    private Plugin _plugin;
    private Quicklinks _quicklinks;

    @BeforeEach
    protected void setUp( ) throws Exception
    {
        super.setUp( );
        _plugin = PluginService.getPlugin( QuicklinksPlugin.PLUGIN_NAME );
        _quicklinks = new Quicklinks( );
        _quicklinks.setTitle( "quicklinks" + new SecureRandom( ).nextLong( ) );
        _quicklinks.setType( QuicklinksType.PORTLET );
        _quicklinks.setWorkgroup( "all" );
        _quicklinks.setRoleKey( Quicklinks.ROLE_NONE );
        _quicklinks.setEnabled( true );
        QuicklinksHome.create( _quicklinks, _plugin );
    }

    @AfterEach
    protected void tearDown( ) throws Exception
    {
        QuicklinksHome.remove( _quicklinks.getId( ), _plugin );
        super.tearDown( );
    }

    @Test
    public void testRemovingARootEntryKeepsTheOrdersOfTheSubEntries( )
    {
        IEntry a = create( "A", EntryHome.ROOT_PARENT_ID, 0 );
        IEntry d = create( "D", EntryHome.ROOT_PARENT_ID, 1 );
        IEntry b = create( "B", d.getId( ), 0 );
        IEntry c = create( "C", d.getId( ), 1 );

        EntryHome.remove( a.getId( ), _plugin );

        assertEquals( 0, order( d ), "the remaining root entry moves up" );
        assertEquals( 0, order( b ), "the first sub-entry keeps its order" );
        assertEquals( 1, order( c ), "the second sub-entry keeps its order" );
    }

    @Test
    public void testCreatingARootEntryKeepsTheOrdersOfTheSubEntries( )
    {
        IEntry d = create( "D", EntryHome.ROOT_PARENT_ID, 0 );
        IEntry b = create( "B", d.getId( ), 0 );
        IEntry c = create( "C", d.getId( ), 1 );

        IEntry first = create( "first", EntryHome.ROOT_PARENT_ID, 0 );

        assertEquals( 0, order( first ), "the new root entry takes the first place" );
        assertEquals( 1, order( d ), "the other root entry moves down" );
        assertEquals( 0, order( b ), "the first sub-entry keeps its order" );
        assertEquals( 1, order( c ), "the second sub-entry keeps its order" );
    }

    @Test
    public void testRemovingAnEntryRemovesItsSubEntries( )
    {
        IEntry parent = create( "parent", EntryHome.ROOT_PARENT_ID, 0 );
        IEntry child = create( "child", parent.getId( ), 0 );
        IEntry grandChild = create( "grandChild", child.getId( ), 0 );

        EntryHome.remove( parent.getId( ), _plugin );

        assertNull( EntryHome.findByPrimaryKey( child.getId( ), _plugin ), "the sub-entry should be removed with its parent" );
        assertNull( EntryHome.findByPrimaryKey( grandChild.getId( ), _plugin ), "the sub-entries should be removed recursively" );
    }

    private int order( IEntry entry )
    {
        IEntry stored = EntryHome.findByPrimaryKey( entry.getId( ), _plugin );
        assertNotNull( stored );

        return stored.getIdOrder( );
    }

    private IEntry create( String strTitle, int nIdParent, int nOrder )
    {
        EntryInternalLink entry = new EntryInternalLink( );
        entry.setEntryType( EntryTypeHome.findByPrimaryKey( ENTRY_TYPE_INTERNAL_LINK, _plugin ) );
        entry.setIdQuicklinks( _quicklinks.getId( ) );
        entry.setIdParent( nIdParent );
        entry.setIdOrder( nOrder );
        entry.setTitle( strTitle );
        entry.setContent( strTitle );

        return EntryHome.create( entry, _plugin );
    }
}
